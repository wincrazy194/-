import re

with open('hc_platform.sql', 'r', encoding='utf-8') as f:
    content = f.read()

lines = content.split('\n')
result = []
skip_structure = False
in_table_def = False

for line in lines:
    # Skip table structure blocks
    if line.startswith('DROP TABLE') or line.startswith('CREATE TABLE'):
        in_table_def = True
        continue
    if in_table_def:
        if line.strip().startswith('INSERT INTO') or line.startswith('SET ') or line.startswith('/*'):
            in_table_def = False
        else:
            continue

    # Skip non-data lines
    if line.startswith('SET FOREIGN_KEY_CHECKS') or line.startswith('SET NAMES'):
        continue
    if line.strip() == '' and len(result) > 0 and result[-1].strip() == '':
        continue

    result.append(line)

with open('data_extract.sql', 'w', encoding='utf-8') as f:
    f.write('-- Demo test data for H2\n')
    f.write('-- Extracted from MySQL dump\n\n')
    f.write('\n'.join(result))

print(f'Done. {len(result)} lines.')
