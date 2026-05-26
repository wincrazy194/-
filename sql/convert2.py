# Extract INSERT statements for essential tables only
essential = [
    'sys_tenant', 'sys_role', 'sys_user', 'sys_user_role',
    'biz_vehicle', 'biz_tank', 'biz_tank_sensor',
    'biz_transport_order', 'biz_order_node_log',
    'biz_alarm', 'biz_alarm_rule',
    'biz_notification_record',
    'biz_demand', 'biz_demand_bid',
    'biz_hydrogen_facility'
]

with open('hc_platform.sql', 'r', encoding='utf-8') as f:
    lines = f.readlines()

result = []
current_table = None
for line in lines:
    # Track which table we're in
    if 'INSERT INTO' in line:
        for t in essential:
            if f'`{t}`' in line:
                current_table = t
                clean = line.replace(' ON DUPLICATE KEY UPDATE', '')
                clean = clean.replace('\\\'', '\'\'')
                result.append(clean)
                break
        else:
            current_table = None
    elif current_table and line.strip().startswith('('):
        # continuation of VALUES
        result.append(line)
    elif not line.strip().startswith('('):
        current_table = None

with open('data_clean.sql', 'w', encoding='utf-8') as f:
    f.write('-- H2 Demo Data - Essential Tables\n\n')
    f.write(''.join(result))

print(f'Done. {len(result)} lines extracted.')
