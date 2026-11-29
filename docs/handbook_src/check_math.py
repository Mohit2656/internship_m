import re

files = [
    'docs/handbook_src/ch01_to_05.py',
    'docs/handbook_src/ch06_to_10.py',
    'docs/handbook_src/ch11_attendance.py',
    'docs/handbook_src/ch12_to_16.py',
    'docs/handbook_src/ch17_to_20.py',
    'docs/handbook_src/ch21_to_23.py',
    'docs/handbook_src/ch24_question_bank.py',
    'docs/handbook_src/ch25_quick_revision.py'
]

for fn in files:
    with open(fn, 'r', encoding='utf-8') as f:
        content = f.read()
    
    # Replace common LaTeX math relics
    new_content = content
    new_content = new_content.replace(r'\\ge', '>=')
    new_content = new_content.replace(r'\ge', '>=')
    new_content = new_content.replace(r'\\le', '<=')
    new_content = new_content.replace(r'\le', '<=')
    new_content = new_content.replace(r'\\times', 'times')
    new_content = new_content.replace(r'\times', 'times')
    new_content = new_content.replace(r'\\dot', 'dot')
    new_content = new_content.replace(r'\dot', 'dot')
    new_content = new_content.replace(r'\\approx', 'approx')
    new_content = new_content.replace(r'\approx', 'approx')
    new_content = new_content.replace(r'\\mathbf{', 'bold(')
    new_content = new_content.replace(r'\mathbf{', 'bold(')
    new_content = new_content.replace(r'\\text{', '"')
    new_content = new_content.replace(r'\text{', '"')
    new_content = new_content.replace(r'\\%', '%')
    new_content = new_content.replace(r'\%', '%')
    new_content = new_content.replace(r'\\phi', 'phi')
    new_content = new_content.replace(r'\phi', 'phi')
    new_content = new_content.replace(r'\\lambda', 'lambda')
    new_content = new_content.replace(r'\lambda', 'lambda')
    new_content = new_content.replace(r'\\Delta', 'Delta')
    new_content = new_content.replace(r'\Delta', 'Delta')
    new_content = new_content.replace(r'\\pi', 'pi')
    new_content = new_content.replace(r'\pi', 'pi')
    new_content = new_content.replace(r'\\sin', 'sin')
    new_content = new_content.replace(r'\sin', 'sin')
    new_content = new_content.replace(r'\\cos', 'cos')
    new_content = new_content.replace(r'\cos', 'cos')
    new_content = new_content.replace(r'\\sqrt', 'sqrt')
    new_content = new_content.replace(r'\sqrt', 'sqrt')
    new_content = new_content.replace(r'\\sum', 'sum')
    new_content = new_content.replace(r'\sum', 'sum')
    new_content = new_content.replace(r'\\cap', 'inter')
    new_content = new_content.replace(r'\cap', 'inter')
    new_content = new_content.replace(r'\\cup', 'union')
    new_content = new_content.replace(r'\cup', 'union')
    new_content = new_content.replace(r'\\in', 'in')
    new_content = new_content.replace(r'\in', 'in')
    new_content = new_content.replace(r'\\to', '->')
    new_content = new_content.replace(r'\to', '->')
    new_content = new_content.replace(r'\\lceil', 'ceil(')
    new_content = new_content.replace(r'\lceil', 'ceil(')
    new_content = new_content.replace(r'\\rceil', ')')
    new_content = new_content.replace(r'\rceil', ')')
    new_content = new_content.replace(r'\\left', '')
    new_content = new_content.replace(r'\left', '')
    new_content = new_content.replace(r'\\right', '')
    new_content = new_content.replace(r'\right', '')
    new_content = new_content.replace(r'\\quad', 'quad')
    new_content = new_content.replace(r'\quad', 'quad')

    if new_content != content:
        print(f"Sanitized math in {fn}")
        with open(fn, 'w', encoding='utf-8') as f:
            f.write(new_content)

print("Check math completed.")
