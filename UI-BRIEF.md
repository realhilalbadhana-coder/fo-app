# DAX app UI brief (for the new Fo app)

## SUPERSEDED Dec 13, 2026 8:36 PM — read this first
He overruled the four-colour template and the neumorphism treatment. His words:
"Nahi aaj ui pura alg rkhna ha wo wale old colour nahi!" — a completely new UI,
not the old colours. The new reference is a dark, flat, minimal auth screen.
Do not add halo, glow or neumorphism unless he says otherwise.

### The new reference (auth screen), as Main described it
Dark near-black page. Small logo and wordmark top-left. Large bold heading
"Log in the account". A short grey paragraph under it. Labelled Email and
Password fields drawn as underlines, not boxes. A "Remember me" checkbox with
"Forget password" on the right. One wide full-width "Sign in" button with a
dark purple-to-blue gradient. "New Here ? Create your Profile" beneath it.
Three glass pills at the bottom carrying Google, Apple and GitHub.
Build the layout from the image itself, not from this description. The image
is NOT yet in this workspace; Main must attach it.
Keep every colour in one place (a single Palette object) so it swaps in one edit
when he answers whether the image colours are exact or a template of his own.



## Palette (from Main, Dec 13 2026 8:27 PM)
- cream `#F2EDE5` — page
- maroon `#541D2B` — accents, active states, primary button
- No orange, no peach, no neon. Glow only while pressed.

Note: `/memory/knowledge/preferences/app-ui-design.md` records a different,
older template (#0B2027, #AACC00, #80B918, #EEF800, sent Dec 8 for the Privex/DAX
phone app). Main's palette for this app wins; flagged to Main.

## Style, in his own words (WhatsApp, Dec 13 2026 8:53 AM)
Ambient Backlit Neumorphism + Soft 3D Floating UI, subtle beveled edges,
diffused halo illumination, realistic soft shadows.
- Matte ivory/off-white surface, precisely rounded geometry, very subtle raised
  look, extremely delicate beveled edges, no hard borders.
- Halo: soft diffused light escaping from behind the shape, spreading around the
  whole perimeter, warm ivory / champagne-white / soft cream, blending into the
  background. Subtle, elegant, physically believable.
- Depth: naturally diffused shadow under floating elements, subtle ambient
  occlusion at edges, no harsh shadows or artificial depth.
- Background: clean warm off-white / light ivory, minimal.
- Strictly forbidden: orange, peach/coral, neon, bright yellow, RGB or
  multicoloured gradients, strong saturated colour.
- Feel: premium physical object inside a digital interface; Apple-like minimal.

## Layout rules from memory (`app-ui-design.md`, still apply)
- Reference screenshots are for LAYOUT, never for colour.
- Plain clean header, no blur, no box, no stray X.
- Icons: plain, unique, no background shape or border behind them.
- Buttons must really work; nothing decorative or fake.
- UI text in English, not Hinglish.
- Everything fits the phone: no black bars, nothing cut off, text centred.
- Chat should feel like a chat: short replies, separate bubbles, not one block.
- His logo in the header where the app name shows (logo file still owed: the one
  he sent came through all black twice).

## Build order for the new app
1. Auth screen (phone + password, GitHub button) in the new style.
2. Chat screen: header, bubbles, composer (mic -> send), press-only glow.
3. Sign-in handoff and delete-account dialogs in the same language.

## Screenshots
No emulator or system image in this box (`android-sdk` has no `emulator/` or
`system-images/`). Options, in order of preference:
1. Install emulator + a system image with sdkmanager, boot it, screenshot the
   real app (slow, one-time).
2. Until then, render the same spec as a local HTML page in the cloud browser
   and screenshot that, labelled as a preview of the layout, not a device shot.

## Reference screenshots
He tried to send one on Dec 13 at 8:23 PM and it arrived black (794x125, every
pixel black) — Main asked him to resend. Get them before copying layout.
