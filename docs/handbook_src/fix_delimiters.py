# Fix 1: ch24_question_bank.py
with open('docs/handbook_src/ch24_question_bank.py', 'r', encoding='utf-8') as f:
    ch24 = f.read()

# Fix unmatched braces from text replacement
ch24 = ch24.replace(r'bold(1}_{"Schedule}}', 'bold(1)_"Schedule"')
ch24 = ch24.replace(r'bold(1}_{"Holiday}}', 'bold(1)_"Holiday"')
ch24 = ch24.replace(r'bold(1}_{"Extra}}', 'bold(1)_"Extra"')
ch24 = ch24.replace(r'bold(1}_"Schedule"', 'bold(1)_"Schedule"')
ch24 = ch24.replace(r'bold(1}_"Holiday"', 'bold(1)_"Holiday"')
ch24 = ch24.replace(r'bold(1}_"Extra"', 'bold(1)_"Extra"')
ch24 = ch24.replace(r'> 1000" km/h}', '> 1000 " km/h"')
ch24 = ch24.replace(r'> 300"s}', '> 300 " s"')
ch24 = ch24.replace(r'< 200"ms}', '< 200 " ms"')
ch24 = ch24.replace(r'1.5"GB}+', '1.5 " GB"+')
ch24 = ch24.replace(r'300"MB}', '300 " MB"')
ch24 = ch24.replace(r'< 40"MB}', '< 40 " MB"')
ch24 = ch24.replace(r'30+" FPS}', '30+ " FPS"')
ch24 = ch24.replace(r'25-30" FPS}', '25-30 " FPS"')
ch24 = ch24.replace(r'100-400"ms}', '100-400 " ms"')
ch24 = ch24.replace(r'("Expected Working Days} == 0)', '("Expected Working Days" == 0)')
ch24 = ch24.replace(r'("Current Date} > "End Date})', '("Current Date" > "End Date")')
ch24 = ch24.replace(r'("Elapsed Days} = D - "Start Date})', '("Elapsed Days" = D - "Start Date")')
ch24 = ch24.replace(r'("Report Number} = ceil(("Elapsed Days} + 1) / 7))', '("Report Number" = ceil(("Elapsed Days" + 1) / 7))')
ch24 = ch24.replace(r'("Cosine Similarity}(A, B)', '("Cosine Similarity"(A, B)')
ch24 = ch24.replace(r'("Match Percentage}', '("Match Percentage"')
ch24 = ch24.replace(r'("Working Days}', '("Working Days"')
ch24 = ch24.replace(r'("Attendance Percentage}', '("Attendance Percentage"')

# Any trailing "}
ch24 = ch24.replace('"}', '"')

with open('docs/handbook_src/ch24_question_bank.py', 'w', encoding='utf-8') as f:
    f.write(ch24)

# Fix 2: ch25_quick_revision.py
with open('docs/handbook_src/ch25_quick_revision.py', 'r', encoding='utf-8') as f:
    ch25 = f.read()

ch25 = ch25.replace(r'> 1000" km/h}', '> 1000 " km/h"')
ch25 = ch25.replace(r'> 300"s}', '> 300 " s"')
ch25 = ch25.replace('"}', '"')

with open('docs/handbook_src/ch25_quick_revision.py', 'w', encoding='utf-8') as f:
    f.write(ch25)

print("Delimiter fixes applied.")
