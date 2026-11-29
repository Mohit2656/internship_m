with open('docs/handbook_src/ch12_to_16.py', 'r', encoding='utf-8') as f:
    lines = f.readlines()
for i, l in enumerate(lines):
    if 'totalWeeks' in l:
        lines[i] = '$ "totalWeeks" = ceil(("endDate" - "startDate" + 1) / 7) $\n'
    elif 'Every week begins on day' in l:
        lines[i] = '- Every week begins on day $(i - 1) times 7 + "startDate"$.\n'
    elif 'Weeks: ' in l:
        lines[i] = '- Weeks: $ceil(21 / 7) = 3$ weeks.\n'
    elif 'If End Date was Friday' in l:
        lines[i] = 'If End Date was Friday, 28 Nov 2026 (24 days, $ceil(24/7) = 4$ weeks):\n'
    elif 'matchScore' in l and 'StudentSkills' in l:
        lines[i] = '$ "matchScore" = (| "StudentSkills" inter "RequiredSkills" |) / (| "RequiredSkills" |) times 100 $\n'
    elif 'matchScore' in l and '4/5' in l:
        lines[i] = '$ "matchScore" = (4 / 5) times 100 = bold(80.0%) $\n'
    elif '8.2' in l and '7.5' in l:
        lines[i] = lines[i].replace(r'8.2 \ge 7.5', '8.2 >= 7.5')
with open('docs/handbook_src/ch12_to_16.py', 'w', encoding='utf-8') as f:
    f.writelines(lines)
print('ch12 fixed.')
