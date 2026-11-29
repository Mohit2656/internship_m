# Styling and Helper Macros for IMS Complete Technical Handbook (Typst)

TYPST_HEADER = """
#set document(title: "IMS - Complete Technical Handbook & Viva Guide", author: "IMS Engineering Team")

#set page(
  paper: "a4",
  margin: (x: 2.4cm, top: 2.8cm, bottom: 2.8cm),
  header: context {
    if counter(page).get().first() > 3 [
      #grid(
        columns: (1fr, auto),
        align: (left + horizon, right + horizon),
        text(size: 8.5pt, fill: rgb("#475569"), font: "Helvetica", weight: "medium", [IMS Technical Handbook & Viva Guide]),
        text(size: 8.5pt, fill: rgb("#64748b"), font: "Helvetica", [Internship Management System])
      )
      #v(-2pt)
      #line(length: 100%, stroke: 0.5pt + rgb("#cbd5e1"))
    ]
  },
  footer: context {
    if counter(page).get().first() > 1 [
      #line(length: 100%, stroke: 0.5pt + rgb("#cbd5e1"))
      #v(2pt)
      #grid(
        columns: (1fr, auto),
        align: (left + horizon, right + horizon),
        text(size: 8pt, fill: rgb("#64748b"), font: "Helvetica", [Department of Computer Engineering | Academic Project]),
        text(size: 8.5pt, fill: rgb("#1e293b"), font: "Helvetica", weight: "bold", [Page #counter(page).display()])
      )
    ]
  }
)

#set text(
  font: "Helvetica",
  size: 10.5pt,
  fill: rgb("#0f172a"),
  spacing: 120%,
  lang: "en"
)

#set par(
  justify: true,
  leading: 0.75em,
  first-line-indent: 0pt
)

#set heading(numbering: "1.1.1 ")

#show heading.where(level: 1): it => block(
  breakable: false,
  below: 14pt,
  above: 24pt,
  [
    #v(6pt)
    #rect(fill: rgb("#1e3a8a"), radius: 4pt, inset: (x: 12pt, y: 8pt))[
      #text(fill: white, size: 16pt, weight: "bold", it.body)
    ]
  ]
)

#show heading.where(level: 2): it => block(
  breakable: false,
  below: 10pt,
  above: 18pt,
  [
    #text(fill: rgb("#1d4ed8"), size: 12.5pt, weight: "bold", it)
  ]
)

#show heading.where(level: 3): it => block(
  breakable: false,
  below: 8pt,
  above: 14pt,
  [
    #text(fill: rgb("#334155"), size: 10.8pt, weight: "bold", it)
  ]
)

#show heading.where(level: 4): it => block(
  breakable: false,
  below: 6pt,
  above: 10pt,
  [
    #text(fill: rgb("#475569"), size: 10pt, weight: "bold", it)
  ]
)

#show raw.where(block: true): it => block(
  fill: rgb("#f8fafc"),
  stroke: 0.5pt + rgb("#e2e8f0"),
  radius: 4pt,
  inset: 8pt,
  width: 100%,
  text(size: 8.5pt, font: "Courier", it)
)

#show raw.where(block: false): it => box(
  fill: rgb("#f1f5f9"),
  radius: 2pt,
  inset: (x: 3pt, y: 1pt),
  text(size: 8.5pt, font: "Courier", fill: rgb("#0f172a"), it)
)

#show table: set text(size: 8.5pt)
#set table(
  stroke: (x, y) => if y == 0 { (bottom: 1.5pt + rgb("#1e3a8a")) } else { 0.5pt + rgb("#e2e8f0") },
  fill: (x, y) => if y == 0 { rgb("#eff6ff") } else if calc.even(y) { rgb("#f8fafc") } else { white }
)

// Reusable callout boxes
#let callout(title: "", body: [], border-color: rgb("#2563eb"), bg-color: rgb("#eff6ff"), title-color: rgb("#1d4ed8")) = block(
  width: 100%,
  stroke: (left: 3.5pt + border-color, rest: 0.5pt + rgb("#cbd5e1")),
  fill: bg-color,
  radius: (right: 4pt),
  inset: (x: 10pt, y: 8pt),
  spacing: 8pt,
  [
    #if title != "" [
      #text(fill: title-color, weight: "bold", size: 9.5pt, title)
      #v(2pt)
    ]
    #text(size: 9pt, body)
  ]
)

#let note(title: "NOTE", body) = callout(title: title, body: body, border-color: rgb("#3b82f6"), bg-color: rgb("#eff6ff"), title-color: rgb("#1d4ed8"))
#let tip(title: "KEY TIP", body) = callout(title: title, body: body, border-color: rgb("#10b981"), bg-color: rgb("#ecfdf5"), title-color: rgb("#047857"))
#let important(title: "CRITICAL CONCEPT", body) = callout(title: title, body: body, border-color: rgb("#f59e0b"), bg-color: rgb("#fffbeb"), title-color: rgb("#b45309"))
#let warning(title: "COMMON MISTAKE", body) = callout(title: title, body: body, border-color: rgb("#ef4444"), bg-color: rgb("#fef2f2"), title-color: rgb("#b91c1c"))

// Cover Page Layout
#let cover_page() = [
  #set page(header: none, footer: none)
  #v(2cm)
  #align(center)[
    #rect(fill: rgb("#eff6ff"), stroke: 1pt + rgb("#bfdbfe"), radius: 6pt, inset: (x: 16pt, y: 6pt))[
      #text(size: 10pt, weight: "bold", fill: rgb("#1d4ed8"), tracking: 1.5pt)[ACADEMIC ENGINEERING CAPSTONE & HANDBOOK]
    ]
    
    #v(1.5cm)
    #text(size: 26pt, weight: "bold", fill: rgb("#0f172a"), font: "Helvetica")[
      INTERNSHIP MANAGEMENT SYSTEM (IMS)
    ]
    
    #v(0.6cm)
    #text(size: 14pt, weight: "medium", fill: rgb("#1e40af"))[
      Complete Project Technical Handbook, Architecture Deep Dive, Engineering Blueprint & Comprehensive Viva Preparation Guide
    ]
    
    #v(1cm)
    #line(length: 60%, stroke: 2pt + rgb("#2563eb"))
    #v(1cm)
    
    #text(size: 11pt, fill: rgb("#334155"))[
      *Enterprise Full-Stack Web Application for Engineering Institutions* \
      *Spring Boot 3.4 · Next.js 16 · React 19 · PostgreSQL 18 · Fastify AI Service · MediaPipe*
    ]
    
    #v(3.5cm)
    
    #grid(
      columns: (1fr, 1fr),
      align: (left, right),
      [
        #text(size: 9pt, fill: rgb("#64748b"))[Target Examinations & Reviews:] \
        #text(size: 9.5pt, weight: "bold", fill: rgb("#1e293b"))[
          • Final-Year B.Tech / MCA Viva Voce \
          • College Technical Evaluation & Demo \
          • Full-Stack & Backend Interviews \
          • System Design & Architecture Rounds
        ]
      ],
      [
        #text(size: 9pt, fill: rgb("#64748b"))[Document Classification:] \
        #text(size: 9.5pt, weight: "bold", fill: rgb("#1e293b"))[
          Institutional Technical Documentation \
          Version 2.5 (60 Database Migrations) \
          Publication Date: November 2026 \
          Status: Verified Implementation
        ]
      ]
    )
  ]
  #pagebreak()
]
"""

TYPST_HEADER += '''
#cover_page()

#set page(header: context {
  if counter(page).get().first() > 3 [
    #grid(
      columns: (1fr, auto),
      align: (left + horizon, right + horizon),
      text(size: 8.5pt, fill: rgb("#475569"), font: "Helvetica", weight: "medium", [IMS Technical Handbook & Viva Guide]),
      text(size: 8.5pt, fill: rgb("#64748b"), font: "Helvetica", [Internship Management System])
    )
    #v(-2pt)
    #line(length: 100%, stroke: 0.5pt + rgb("#cbd5e1"))
  ]
})

#outline(title: "Comprehensive Table of Contents", depth: 3, indent: 1.5em)
#pagebreak()
'''
def get_preamble():
    return TYPST_HEADER
