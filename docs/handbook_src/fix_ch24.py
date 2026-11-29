with open('docs/handbook_src/ch24_question_bank.py', 'r', encoding='utf-8') as f:
    text = f.read()

# Exact line repairs
text = text.replace(r'($"radians} = "degrees} times \frac{pi}{180}$)', r'(radians = degrees $times pi / 180$)')
text = text.replace('$"EAR} < 0.20$', '$"EAR" < 0.20$')
text = text.replace('$"Expected Working Days} == 0$', '$"Expected Working Days" == 0$')
text = text.replace('$"Current Date} > "End Date}$', '$"Current Date" > "End Date"$')
text = text.replace(r'$\mathbb{R}^{384}$', '$RR^384$')
text = text.replace(r'\frac{2}{4}', '(2 / 4)')
text = text.replace(r'$S inter R = \{"Java, Spring Boot}\}$', r'$S inter R = {"Java", "Spring Boot"}$')
text = text.replace(r'$O(\log N)$', '$O(log N)$')
text = text.replace('$"EAR} = "constant}$', '$"EAR" = "constant"$')
text = text.replace('($0.18 -> "blink}$, $0.32 -> "open}$)', '($0.18 -> "blink"$, $0.32 -> "open"$)')

# Any remaining occurrences of "}
text = text.replace('"}', '"')

with open('docs/handbook_src/ch24_question_bank.py', 'w', encoding='utf-8') as f:
    f.write(text)

print("ch24 clean applied.")
