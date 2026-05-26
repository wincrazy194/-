import re

with open('sql/hc_platform.sql', 'r', encoding='utf-8') as f:
    dump = f.read()

out = []
out.append('-- Auto-generated from hc_platform.sql dump (2026-05-14)')
out.append('-- Complete schema matching data.sql INSERT column order')
out.append('')

for m in re.finditer(
    r'-- Table structure for (\w+)\n.*?CREATE TABLE `\w+`\s*\((.+?)\)\s*ENGINE',
    dump, re.DOTALL
):
    name = m.group(1)
    body = m.group(2)
    lines = body.strip().split('\n')
    clean_lines = []
    for line in lines:
        line = line.strip()
        if not line:
            continue
        line = re.sub(r' CHARACTER SET \w+ COLLATE [^ ]+', '', line)
        line = re.sub(r' USING BTREE', '', line)
        # Keep backtick quoting from dump (needed for reserved words like 'condition')
        clean_lines.append(line)

    ddl = 'CREATE TABLE IF NOT EXISTS ' + name + ' (\n    ' + '\n    '.join(clean_lines) + '\n);'
    out.append(ddl)
    out.append('')

with open('hydro-platform/hydro-application/src/main/resources/schema.sql', 'w', encoding='utf-8') as f:
    f.write('\n'.join(out))

print(f'Generated schema with {len([l for l in out if "CREATE TABLE" in l])} tables')
