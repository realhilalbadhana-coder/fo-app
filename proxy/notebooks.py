"""Private, named groups of chats. The HTTP layer supplies only the session account."""
from datetime import datetime, timezone
import secrets

MAX_NOTEBOOKS = 32
MAX_CHATS = 50
MAX_NAME = 64
PATHS = frozenset('/api/notebooks/' + route for route in (
    'list', 'open', 'create', 'rename', 'add', 'remove', 'delete',
))


class NotebookError(Exception):
    def __init__(self, status, code, message):
        super().__init__(message)
        self.status, self.code, self.message = status, code, message


def _now():
    return datetime.now(timezone.utc).isoformat()


def _name(value):
    name = ' '.join(value.split()) if isinstance(value, str) else ''
    if not name or len(name) > MAX_NAME:
        raise NotebookError(400, 'notebook_name', 'Use a notebook name between 1 and 64 characters.')
    return name


def _find(rows, book_id):
    row = rows.get(book_id) if isinstance(book_id, str) else None
    if row is None:
        raise NotebookError(404, 'not_found', 'No such notebook.')
    return row


def _summary(row, own_chats):
    return {'id': row['id'], 'name': row['name'], 'updatedAt': row['updatedAt'],
            'count': sum(cid in own_chats for cid in row['chatIds'])}


def handle(store, account_id, path, body, own_chats):
    """Membership points to text chats already visible in this account, never to Wajo."""
    operation = path.rsplit('/', 1)[-1]
    book_id = body.get('id')
    if operation == 'list':
        rows = store.read_notebooks(account_id)
        return 200, {'notebooks': [_summary(row, own_chats) for row in
                      sorted(rows.values(), key=lambda r: r['updatedAt'], reverse=True)]}
    if operation == 'open':
        book = _find(store.read_notebooks(account_id), book_id)
        return 200, {'notebook': _summary(book, own_chats),
                     'chats': [own_chats[cid] for cid in book['chatIds'] if cid in own_chats]}

    def edit(rows):
        now = _now()
        if operation == 'create':
            name = _name(body.get('name'))
            if len(rows) >= MAX_NOTEBOOKS:
                raise NotebookError(409, 'notebook_limit', 'You can keep up to 32 notebooks.')
            ident = 'book_' + secrets.token_hex(12)
            row = {'id': ident, 'name': name, 'updatedAt': now, 'chatIds': []}
            rows[ident] = row
            return 201, {'notebook': _summary(row, own_chats)}
        row = _find(rows, book_id)
        if operation == 'delete':
            del rows[book_id]
            return 200, {'deleted': True}
        if operation == 'rename':
            row['name'] = _name(body.get('name'))
        if operation in ('add', 'remove'):
            chat_id = body.get('chatId')
            if not isinstance(chat_id, str) or chat_id not in own_chats:
                raise NotebookError(404, 'not_found', 'No such chat.')
            members = [cid for cid in row['chatIds'] if cid in own_chats]
            if operation == 'add' and chat_id not in members:
                if len(members) >= MAX_CHATS:
                    raise NotebookError(409, 'notebook_full', 'This notebook already contains 50 chats.')
                members.append(chat_id)
            if operation == 'remove':
                members = [cid for cid in members if cid != chat_id]
            row['chatIds'] = members
        row['updatedAt'] = now
        return 200, {'notebook': _summary(row, own_chats)}

    return store.update_notebooks(account_id, edit)
