with open('docs/handbook_src/ch25_quick_revision.py', 'r', encoding='utf-8') as f:
    text = f.read()

# Fix formula line
text = text.replace('("Elapsed Days} + 1)', '("Elapsed Days" + 1)')
text = text.replace('("Today} > "End Date})', '("Today" > "End Date")')
text = text.replace('"Elapsed Days}', '"Elapsed Days"')
text = text.replace('"Today}', '"Today"')
text = text.replace('"End Date}', '"End Date"')

# Replace quotes in responses
text = text.replace('- *Wrong Response:* "No, my app blocks all spoofing."', '- *Wrong Response:* [No, my app blocks all spoofing.]')
text = text.replace('- *Wrong Response:* "Monoliths are outdated; microservices are better."', '- *Wrong Response:* [Monoliths are outdated; microservices are better.]')
text = text.replace('- *Wrong Response:* "Because React is trendy."', '- *Wrong Response:* [Because React is trendy.]')
text = text.replace('- *Wrong Response:* "They cannot use the system."', '- *Wrong Response:* [They cannot use the system.]')

# Fix Correct Responses
text = text.replace('- *Correct Response:* "Examiner, that is a valid concern.', '- *Correct Response:* [Examiner, that is a valid concern.')
text = text.replace('and stale location ages ($> 300 " s"$)."\n', 'and stale location ages ($> 300 " s"$).]\n')
text = text.replace('- *Correct Response:* "A distributed microservice architecture', '- *Correct Response:* [A distributed microservice architecture')
text = text.replace('that would degrade the JVM heap."\n', 'that would degrade the JVM heap.]\n')
text = text.replace('- *Correct Response:* "Next.js 16 provides React Server Components,', '- *Correct Response:* [Next.js 16 provides React Server Components,')
text = text.replace('and MediaPipe."\n', 'and MediaPipe.]\n')
text = text.replace('- *Correct Response:* "IMS natively supports Work-From-Home', '- *Correct Response:* [IMS natively supports Work-From-Home')
text = text.replace('solely via MediaPipe Edge AI and task logs."\n', 'solely via MediaPipe Edge AI and task logs.]\n')

# Fix quote in tip
text = text.replace('offer immediately: *"I can show you the exact implementation in the source code right now."*', 'offer immediately: [I can show you the exact implementation in the source code right now.]')

# Fix pitch quotes
text = text.replace('#quote(block: true)[\n"Good morning, examiners.', '#quote(block: true)[\nGood morning, examiners.')
text = text.replace('paperless, tamper-proof academic pipeline."\n]', 'paperless, tamper-proof academic pipeline.\n]')
text = text.replace('#quote(block: true)[\n"Respected examiners, university internships', '#quote(block: true)[\nRespected examiners, university internships')
text = text.replace('look forward to demonstrating the live system."\n]', 'look forward to demonstrating the live system.\n]')

with open('docs/handbook_src/ch25_quick_revision.py', 'w', encoding='utf-8') as f:
    f.write(text)

print("ch25 cleaned successfully.")
