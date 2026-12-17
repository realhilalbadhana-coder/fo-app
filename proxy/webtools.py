"""Real web reading for the owner's Task runs: fetch a page, or search when no page is named.

Only http and https are allowed, private and link-local addresses are refused, responses are
capped, and everything returns plain text so a page can be handed to the model as evidence.
"""
import html
import ipaddress
import re
import socket
import urllib.error
import urllib.parse
import urllib.request

USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124 Mobile Safari/537.36"
MAX_BYTES = 2_000_000
MAX_TEXT = 8000
TIMEOUT = 15
URL_IN_TEXT = re.compile(r"https?://[^\s<>\"')\]]+", re.IGNORECASE)


class WebError(Exception):
    def __init__(self, code, message):
        super().__init__(message)
        self.code = code
        self.message = message


def urls_in(text):
    seen = []
    for match in URL_IN_TEXT.findall(text or ""):
        cleaned = match.rstrip(".,;:")
        if cleaned not in seen:
            seen.append(cleaned)
    return seen[:3]


def _blocked_host(host):
    if not host:
        return True
    lowered = host.lower()
    if lowered in ("localhost", "localhost.localdomain") or lowered.endswith(".local") or lowered.endswith(".internal"):
        return True
    try:
        infos = socket.getaddrinfo(host, None)
    except OSError:
        return True
    for info in infos:
        try:
            address = ipaddress.ip_address(info[4][0])
        except ValueError:
            return True
        if address.is_private or address.is_loopback or address.is_link_local or address.is_reserved or address.is_multicast:
            return True
    return False


def _clean(page):
    page = re.sub(r"(?is)<(script|style|noscript|svg|head)[^>]*>.*?</\1>", " ", page)
    page = re.sub(r"(?is)<!--.*?-->", " ", page)
    page = re.sub(r"(?i)</(p|div|li|tr|h[1-6]|section|article|br)>", "\n", page)
    page = re.sub(r"(?s)<[^>]+>", " ", page)
    text = html.unescape(page)
    text = re.sub(r"[ \t\r\f\v]+", " ", text)
    text = re.sub(r"\n\s*\n+", "\n\n", text)
    return text.strip()


def fetch(url, timeout=TIMEOUT):
    parsed = urllib.parse.urlsplit(url)
    if parsed.scheme not in ("http", "https") or not parsed.hostname:
        raise WebError("bad_url", "Only http and https pages can be opened.")
    if _blocked_host(parsed.hostname):
        raise WebError("blocked_host", "That address is not a public website.")
    request = urllib.request.Request(url, headers={
        "User-Agent": USER_AGENT,
        "Accept": "text/html,application/xhtml+xml,application/json;q=0.9,text/plain;q=0.8,*/*;q=0.5",
        "Accept-Language": "en-IN,en;q=0.9",
    })
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            raw = response.read(MAX_BYTES)
            final_url = response.geturl()
            status = response.status
            content_type = response.headers.get("Content-Type", "")
    except urllib.error.HTTPError as error:
        raise WebError("http_%d" % error.code, "The site answered %d." % error.code) from None
    except (TimeoutError, socket.timeout):
        raise WebError("timeout", "The site did not answer in time.") from None
    except OSError as error:
        raise WebError("unreachable", "The site could not be reached (%s)." % type(error).__name__) from None
    charset = "utf-8"
    match = re.search(r"charset=([\w-]+)", content_type or "", re.IGNORECASE)
    if match:
        charset = match.group(1)
    try:
        body = raw.decode(charset, "replace")
    except LookupError:
        body = raw.decode("utf-8", "replace")
    text = _clean(body) if "html" in (content_type or "") or "<html" in body[:400].lower() else body.strip()
    title = ""
    found = re.search(r"(?is)<title[^>]*>(.*?)</title>", body)
    if found:
        title = html.unescape(re.sub(r"\s+", " ", found.group(1))).strip()
    if not text:
        raise WebError("empty", "That page had no readable text.")
    return {"url": url, "finalUrl": final_url, "status": status, "title": title[:200],
            "text": text[:MAX_TEXT], "truncated": len(text) > MAX_TEXT, "raw": body[:400000]}


def _bing_results(raw, limit):
    results = []
    for block in re.findall(r'(?is)<li class="b_algo".*?</li>', raw):
        link = re.search(r'(?is)<h2[^>]*>\s*<a[^>]+href="([^"]+)"[^>]*>(.*?)</a>', block)
        if not link:
            continue
        title = html.unescape(re.sub(r"<[^>]+>", "", link.group(2))).strip()
        snippet = ""
        found = re.search(r'(?is)<p[^>]*>(.*?)</p>', block)
        if found:
            snippet = html.unescape(re.sub(r"<[^>]+>", "", found.group(1))).strip()
        if title:
            results.append({"title": title[:160], "url": html.unescape(link.group(1)), "snippet": snippet[:400]})
        if len(results) >= limit:
            break
    return results


def search(query, limit=5, timeout=TIMEOUT):
    """A public results page, read the same way as any other page. Returns [] when blocked."""
    if not (query or "").strip():
        raise WebError("bad_query", "Nothing to search for.")
    endpoints = (
        "https://www.bing.com/search?q=" + urllib.parse.quote_plus(query) + "&setlang=en",
        "https://html.duckduckgo.com/html/?q=" + urllib.parse.quote_plus(query),
    )
    for endpoint in endpoints:
        try:
            page = fetch(endpoint, timeout=timeout)
        except WebError:
            continue
        raw = page.get("raw") or ""
        results = _bing_results(raw, limit)
        if results:
            return results
    return []


SEARCH_WORDS = ("check", "find", "look up", "search", "result", "results", "online", "on the",
                "website", "site", "web", "google", "please", "can you", "could you", "me")


def search_query(message):
    """A short query built from what he asked, with the filler words dropped."""
    words = [word for word in re.split(r"\s+", re.sub(r"https?://\S+", " ", message or ""))
             if word and word.lower().strip(".,?!") not in SEARCH_WORDS]
    return " ".join(words)[:200].strip()


def context_for(message, max_pages=2, allow_search=True):
    """What the app actually read for this task, ready to put in front of the model."""
    notes = []
    used = []
    targets = urls_in(message)
    for url in targets[:max_pages]:
        try:
            page = fetch(url)
            used.append(url)
            notes.append("Page the app read: %s\nTitle: %s\n%s" % (
                page["finalUrl"], page["title"] or "(no title)", page["text"]))
        except WebError as error:
            notes.append("The app tried to open %s and failed: %s" % (url, error.message))
    if not targets and allow_search:
        query = search_query(message)
        if query:
            try:
                results = search(query, limit=5)
            except WebError:
                results = []
            if results:
                lines = ["Search results the app read for %r:" % query]
                for index, row in enumerate(results, 1):
                    lines.append("%d. %s <%s>\n   %s" % (index, row["title"], row["url"], row["snippet"]))
                notes.append("\n".join(lines))
                used.append("search:" + query)
                try:
                    page = fetch(results[0]["url"])
                    used.append(results[0]["url"])
                    notes.append("Top result the app read: %s\nTitle: %s\n%s" % (
                        page["finalUrl"], page["title"] or "(no title)", page["text"]))
                except WebError as error:
                    notes.append("The app tried to open the top result and failed: %s" % error.message)
    return {"fetched": used, "text": "\n\n".join(notes)}
