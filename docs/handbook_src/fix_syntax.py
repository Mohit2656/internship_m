# 1. Fix styles.py margin
with open('docs/handbook_src/styles.py', 'r', encoding='utf-8') as f:
    st = f.read()
st = st.replace('margin: (y: 8pt),', 'spacing: 8pt,')
with open('docs/handbook_src/styles.py', 'w', encoding='utf-8') as f:
    f.write(st)

# 2. Fix ch11_attendance.py
with open('docs/handbook_src/ch11_attendance.py', 'r', encoding='utf-8') as f:
    ch11 = f.read()
ch11 = ch11.replace(r'$$R = 6,371,000\text{ meters (6,371 km)}$$', r'$ R = 6,371,000 " meters (6,371 km)" $')
ch11 = ch11.replace(r'$$\phi_1 = \text{lat}_1 \times \frac{\pi}{180}, \quad \phi_2 = \text{lat}_2 \times \frac{\pi}{180}$$', r'$ phi_1 = "lat"_1 times pi / 180, quad phi_2 = "lat"_2 times pi / 180 $')
ch11 = ch11.replace(r'$$\Delta\phi = \phi_2 - \phi_1, \quad \Delta\lambda = (\text{lon}_2 - \text{lon}_1) \times \frac{\pi}{180}$$', r'$ Delta phi = phi_2 - phi_1, quad Delta lambda = ("lon"_2 - "lon"_1) times pi / 180 $')
ch11 = ch11.replace(r'$$a = \sin^2\left(\frac{\Delta\phi}{2}\right) + \cos(\phi_1) \dot \cos(\phi_2) \dot \sin^2\left(\frac{\Delta\lambda}{2}\right)$$', r'$ a = sin^2((Delta phi) / 2) + cos(phi_1) dot cos(phi_2) dot sin^2((Delta lambda) / 2) $')
ch11 = ch11.replace(r'$$c = 2 \dot \text{atan2}(\sqrt{a}, \sqrt{1 - a})$$', r'$ c = 2 dot "atan2"(sqrt(a), sqrt(1 - a)) $')
ch11 = ch11.replace(r'$$d = R \dot c = 6,371,000 \dot c$$', r'$ d = R dot c = 6,371,000 dot c $')
ch11 = ch11.replace(r'$$EAR = \frac{\|p_2 - p_6\| + \|p_3 - p_5\|}{2 \|p_1 - p_4\|}$$', r'$ "EAR" = (norm(p_2 - p_6) + norm(p_3 - p_5)) / (2 dot norm(p_1 - p_4)) $')
ch11 = ch11.replace(r'\text{', r'"').replace(r'\le', r'<=').replace(r'\times', r'times').replace(r'\circ', r'deg').replace(r'\quad', r'quad')
ch11 = ch11.replace(r'\phi', r'phi').replace(r'\lambda', r'lambda').replace(r'\Delta', r'Delta').replace(r'\cos', r'cos').replace(r'\sin', r'sin').replace(r'\dot', r'dot')
ch11 = ch11.replace(r'\mathbf{', r'bold(').replace(r'\%', r'%')
with open('docs/handbook_src/ch11_attendance.py', 'w', encoding='utf-8') as f:
    f.write(ch11)

# 3. Fix ch12_to_16.py
with open('docs/handbook_src/ch12_to_16.py', 'r', encoding='utf-8') as f:
    ch12 = f.read()
ch12 = ch12.replace(r'$$\text{totalWeeks} = \left\lceil \frac{\text{endDate} - \text{startDate} + 1}{7} \right\rceil$$', r'$ "totalWeeks" = ceil(("endDate" - "startDate" + 1) / 7) $')
ch12 = ch12.replace(r'$$\text{matchScore} = \left( \frac{|\text{StudentSkills} \cap \text{RequiredSkills}|}{|\text{RequiredSkills}|} \right) \times 100$$', r'$ "matchScore" = (| "StudentSkills" inter "RequiredSkills" |) / (| "RequiredSkills" |) times 100 $')
ch12 = ch12.replace(r'$$\text{matchScore} = \left(\frac{4}{5}\right) \times 100 = \mathbf{80.0\%}$$', r'$ "matchScore" = (4 / 5) times 100 = bold(80.0%) $')
with open('docs/handbook_src/ch12_to_16.py', 'w', encoding='utf-8') as f:
    f.write(ch12)

# 4. Fix ch24_question_bank.py
with open('docs/handbook_src/ch24_question_bank.py', 'r', encoding='utf-8') as f:
    ch24 = f.read()
ch24 = ch24.replace(r'$d = 2 R \dot \arcsin\left(\sqrt{\sin^2\left(\frac{\Delta \phi}{2}\right) + \cos(\phi_1)\cos(\phi_2)\sin^2\left(\frac{\Delta \lambda}{2}\right)}\right)$', r'$ d = 2 R dot arcsin(sqrt(sin^2((Delta phi) / 2) + cos(phi_1) cos(phi_2) sin^2((Delta lambda) / 2))) $')
ch24 = ch24.replace(r'$\text{EAR} = \frac{\|p_2 - p_6\| + \|p_3 - p_5\|}{2 \dot \|p_1 - p_4\|}$', r'$ "EAR" = (norm(p_2 - p_6) + norm(p_3 - p_5)) / (2 dot norm(p_1 - p_4)) $')
ch24 = ch24.replace(r'$\text{Working Days} = \sum_{d = \text{Start}}^{\min(\text{Today}, \text{End})} \Big( \mathbf{1}_{\text{Schedule}}(d) \dot (1 - \mathbf{1}_{\text{Holiday}}(d)) + \mathbf{1}_{\text{Extra}}(d) \Big)$', r'$ "Working Days" = sum_(d="Start")^(min("Today", "End")) (bold(1)_"Schedule"(d) dot (1 - bold(1)_"Holiday"(d)) + bold(1)_"Extra"(d)) $')
ch24 = ch24.replace(r'$\text{Attendance Percentage} = \frac{\text{PRESENT} + (0.5 \times \text{HALF\_DAY})}{\text{Expected Working Days}} \times 100$', r'$ "Attendance %" = ("PRESENT" + 0.5 times "HALF_DAY") / "Expected Working Days" times 100 $')
ch24 = ch24.replace(r'$\text{Elapsed Days} = D - \text{Start Date}$', r'$ "Elapsed Days" = D - "Start Date" $')
ch24 = ch24.replace(r'$\text{Report Number} = \left\lceil \frac{\text{Elapsed Days} + 1}{7} \right\rceil$', r'$ "Report #" = ceil(("Elapsed Days" + 1) / 7) $')
ch24 = ch24.replace(r'$\text{Cosine Similarity}(A, B) = \frac{A \dot B}{\|A\| \|B\|} = \frac{\sum_{i=1}^n A_i B_i}{\sqrt{\sum_{i=1}^n A_i^2} \sqrt{\sum_{i=1}^n B_i^2}}$', r'$ "Cosine Sim"(A, B) = (A dot B) / (norm(A) norm(B)) = (sum A_i B_i) / (sqrt(sum A_i^2) sqrt(sum B_i^2)) $')
ch24 = ch24.replace(r'$\text{Match Percentage} = \frac{|S \cap R|}{|R|} \times 100$', r'$ "Match %" = (|S inter R|) / (|R|) times 100 $')
with open('docs/handbook_src/ch24_question_bank.py', 'w', encoding='utf-8') as f:
    f.write(ch24)

print('Syntax fixes successfully applied.')
