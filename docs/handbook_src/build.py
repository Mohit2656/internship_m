import os
import sys
import subprocess
import pymupdf

import styles
import ch01_to_05
import ch06_to_10
import ch11_attendance
import ch12_to_16
import ch17_to_20
import ch21_to_23
import ch24_question_bank
import ch25_quick_revision

def main():
    print("=== IMS Complete Technical Handbook Builder ===")
    
    typst_parts = []
    
    # Preamble & Layout
    print("Loading styles and layout...")
    typst_parts.append(styles.get_preamble())
    
    # Ch 1 - 5
    print("Loading Chapters 1 - 5...")
    typst_parts.append(ch01_to_05.get_ch01_intro())
    typst_parts.append(ch01_to_05.get_ch02_techstack())
    typst_parts.append(ch01_to_05.get_ch03_architecture())
    typst_parts.append(ch01_to_05.get_ch04_folders())
    typst_parts.append(ch01_to_05.get_ch05_database())
    
    # Ch 6 - 10
    print("Loading Chapters 6 - 10...")
    typst_parts.append(ch06_to_10.get_ch06_auth())
    typst_parts.append(ch06_to_10.get_ch07_student_dashboard())
    typst_parts.append(ch06_to_10.get_ch08_mentor_dashboard())
    typst_parts.append(ch06_to_10.get_ch09_admin_dashboard())
    typst_parts.append(ch06_to_10.get_ch10_lifecycle())
    
    # Ch 11
    print("Loading Chapter 11 (Attendance Master Subsystem)...")
    typst_parts.append(ch11_attendance.get_ch11_attendance())
    
    # Ch 12 - 16
    print("Loading Chapters 12 - 16...")
    typst_parts.append(ch12_to_16.get_ch12_progress_reports())
    typst_parts.append(ch12_to_16.get_ch13_opportunities())
    typst_parts.append(ch12_to_16.get_ch14_ai_service())
    typst_parts.append(ch12_to_16.get_ch15_reports_analytics())
    typst_parts.append(ch12_to_16.get_ch16_notifications())
    
    # Ch 17 - 20
    print("Loading Chapters 17 - 20...")
    typst_parts.append(ch17_to_20.get_ch17_apis())
    typst_parts.append(ch17_to_20.get_ch18_security())
    typst_parts.append(ch17_to_20.get_ch19_testing())
    typst_parts.append(ch17_to_20.get_ch20_running_locally())
    
    # Ch 21 - 23
    print("Loading Chapters 21 - 23...")
    typst_parts.append(ch21_to_23.get_ch21_system_design())
    typst_parts.append(ch21_to_23.get_ch22_problems_solutions())
    typst_parts.append(ch21_to_23.get_ch23_limitations_future())
    
    # Ch 24 & 25
    print("Loading Chapter 24 (150+ Viva Questions)...")
    typst_parts.append(ch24_question_bank.get_content())
    print("Loading Chapter 25 (Quick Revision & Presentation Walkthrough)...")
    typst_parts.append(ch25_quick_revision.get_content())
    
    full_typst = "\n\n#pagebreak()\n\n".join(typst_parts)
    
    typ_path = "docs/IMS_Complete_Project_Technical_Handbook.typ"
    pdf_path = "docs/IMS_Complete_Project_Technical_Handbook.pdf"
    md_path = "docs/IMS_Complete_Project_Technical_Handbook.md"
    
    print(f"Writing Typst source file to {typ_path}...")
    with open(typ_path, "w", encoding="utf-8") as f:
        f.write(full_typst)
    print(f"Typst source written: {len(full_typst)} chars, {len(full_typst.splitlines())} lines.")
    
    # Compile Typst to PDF
    typst_bin = "/opt/homebrew/bin/typst"
    if not os.path.exists(typst_bin):
        typst_bin = "typst"
        
    print(f"Compiling Typst to PDF via {typst_bin}...")
    cmd = [typst_bin, "compile", typ_path, pdf_path]
    res = subprocess.run(cmd, capture_output=True, text=True)
    
    if res.returncode != 0:
        print("\n!!! ERROR compiling Typst !!!")
        print(res.stderr)
        sys.exit(1)
    else:
        print("\nTypst compilation SUCCESSFUL!")
        if res.stderr:
            print("Warnings / Info:\n", res.stderr)
            
    # Inspect PDF with PyMuPDF
    doc = pymupdf.open(pdf_path)
    page_count = doc.page_count
    file_size_mb = os.path.getsize(pdf_path) / (1024 * 1024)
    print(f"\n==========================================")
    print(f"PDF GENERATED SUCCESSFULLY:")
    print(f"File: {pdf_path}")
    print(f"Page Count: {page_count} pages")
    print(f"File Size: {file_size_mb:.2f} MB")
    print(f"==========================================\n")
    
    # Generate clean Markdown companion
    print(f"Generating clean Markdown file at {md_path}...")
    md_lines = []
    md_lines.append("# Internship Management System (IMS) — Complete Technical Documentation & Interview Preparation Handbook\n")
    md_lines.append("> Authoritative full-stack technical handbook for project viva, college evaluations, technical interviews, and system design defenses.\n")
    md_lines.append(f"> Generated document contains {page_count} formatted pages.\n\n---\n\n")
    
    for line in full_typst.splitlines():
        if line.startswith("= "):
            md_lines.append("\n# " + line[2:])
        elif line.startswith("== "):
            md_lines.append("\n## " + line[3:])
        elif line.startswith("=== "):
            md_lines.append("\n### " + line[4:])
        elif line.startswith("==== "):
            md_lines.append("\n#### " + line[5:])
        elif line.strip().startswith("#note(["):
            content = line.strip()[7:-2]
            md_lines.append(f"> *NOTE:* {content}")
        elif line.strip().startswith("#tip(["):
            content = line.strip()[6:-2]
            md_lines.append(f"> *TIP:* {content}")
        elif line.strip().startswith("#important(["):
            content = line.strip()[12:-2]
            md_lines.append(f"> *IMPORTANT:* {content}")
        elif line.strip().startswith("#warning(["):
            content = line.strip()[10:-2]
            md_lines.append(f"> *WARNING:* {content}")
        elif line.strip().startswith("#pagebreak()"):
            md_lines.append("\n---\n")
        elif line.strip().startswith("#outline(") or line.strip().startswith("#set ") or line.strip().startswith("#let ") or line.strip().startswith("#align(") or line.strip().startswith("#rect(") or line.strip().startswith("#text("):
            continue
        else:
            md_lines.append(line)
            
    with open(md_path, "w", encoding="utf-8") as f:
        f.write("\n".join(md_lines))
    print(f"Markdown file written: {os.path.getsize(md_path) / 1024:.2f} KB.")
    print("All tasks completed successfully!")

if __name__ == "__main__":
    main()
