Based on the current implementation in analysis.ts, skill-catalog.ts, and ResumeAnalysisService.java, the parser currently uses resume-extract (oksomu/resume-ner, DistilBERT NER) plus dictionary matching (skills-catalog.json) only for skills.

Here are the highest-impact ways to improve it next, ordered by ROI:

1. Add Section-Aware Fallback & Normalization for Education, Experience, and Certifications

Right now in toAnalysisResult, only skills gets a text-scanning fallback (scanSkillsInText). experience, education, and certifications come straight from NER (parsed.experience, parsed.education, parsed.certifications) with only whitespace cleanup:

Section splitting: Split raw extracted text into sections (Education, Experience / Internships / Projects, Certifications / Licenses / Courses, Technical Skills)—similar to how jd-analysis.ts classifies JD sections.
Fallback parsers per section:
Education: Parse Indian degree patterns (B.E., B.Tech, Diploma, HSC, SSC), branch names (Computer Engineering, CSE, IT), CGPA/percentage lines, and college/university names when DistilBERT splits or misses them.
Experience / Internships: Extract role, organization, and date ranges (MM/YYYY – Present, May 2025 – Jul 2025) from Experience/Internship headings and merge/deduplicate with NER results.
Certifications: Extract bulleted/line-separated items under Certifications / Courses (e.g., NPTEL, Coursera, AWS, Udemy) instead of relying solely on NER tags.
2. Surface Unknown NER Skills Instead of Dropping Them Silently

In normalizeSkills, any skill extracted by NER that does not match canonicalSkills in skills-catalog.json is discarded (if (!candidate) continue;):

Expand skills-catalog.json (and keep ai-service/src/skills-catalog.json identical to backend/src/main/resources/skills-catalog.json, as enforced by benchmark.test.ts) with domain aliases students commonly use (e.g., Agentic AI/LLM tooling, college coursework stacks, cloud/DevOps tools).
Use existing suggestions: StudentSkillService.java and professional-profile.ts already model skill suggestions; routing unmatched NER skill candidates into suggestions lets students approve them in one click without polluting opportunity matching with noise.
3. Fix Two-Column PDF Ordering & Scanned-PDF Handling

analyzeResume delegates PDF extraction directly to extractTextFromPdf(bytes) and rejects anything under 20 alphanumeric characters with INSUFFICIENT_EXTRACTABLE_TEXT:

Column-aware PDF extraction: Two-column resumes (Canva, Overleaf/LaTeX) often merge lines across left and right columns horizontally, breaking NER context windows. Grouping PDF text runs by X-column bounding boxes before feeding NER dramatically improves experience/education grouping.
OCR fallback or explicit user error: Canva/image-exported PDFs currently surface the generic "We couldn't analyze this resume. Please try again." in ResumeAnalysisService.java. Either add a local OCR fallback (tesseract.js) when extracted text is empty, or pass a specific error code back so the UI tells the student to upload a text-selectable PDF/DOCX.
4. Unify Skill Sync Between SkillProfileCard and ResumeCorrectionEditor

Now that students can edit Parsed resume information (resume_corrections via ResumeCorrectionEditor.tsx) alongside SkillProfileCard.tsx (student_skills):

Keep skills synchronized when a student saves ResumeCorrectionEditor (or remove duplicate skill editing from one of the two places so there's a single source of truth).
5. Build a Real-Campus Benchmark Suite (and Optional Local LLM Tier)
Add anonymized sample PDFs/DOCXs covering the actual templates your students upload (Overleaf single-column, Canva two-column, Word .docx, scanned PDF) to ai-service/test/ and score extraction precision/recall on all 4 fields (skills, experience, education, certifications).
For a much larger accuracy jump without cloud APIs, ai-service can run a small local quantized LLM (e.g., Qwen2.5-1.5B/3B-Instruct via local Ollama/node-llama-cpp) to output strict JSON matching ResumeAnalysisResult, keeping the existing DistilBERT NER + regex pipeline as the fast fallback when latency/CPU budget is tight.

If you'd like, we can start by implementing #1 (section-aware fallback for Education, Experience, and Certifications) or #2 (catalog + unmatched skill suggestions) directly in ai-service/.