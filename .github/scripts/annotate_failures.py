"""Shows the failed tests as annotations on the page of a GitHub Actions run.

    annotate_failures.py junit <folder>   JUnit XML reports of Gradle
    annotate_failures.py tap <file>       output of node --test

Only reports: it never changes the result of the job.
"""
import pathlib
import re
import sys
import xml.etree.ElementTree as ElementTree

LIMIT = 10  # GitHub shows ten errors for each step


def junit(folder):
    for report in sorted(pathlib.Path(folder).glob("*.xml")):
        for case in ElementTree.parse(report).getroot().iter("testcase"):
            for problem in case.findall("failure") + case.findall("error"):
                trace = (problem.text or problem.get("message") or "").strip().splitlines()
                causes = [line for line in trace[1:] if line.startswith("Caused by:")]
                own = [line.strip() for line in trace if "com.lorenzodm" in line and line.lstrip().startswith("at ")][:3]
                name = f"{case.get('classname', '').split('.')[-1]}.{case.get('name')}"
                yield name, "\n".join(trace[:3] + causes[-2:] + own)


def tap(file):
    lines = pathlib.Path(file).read_text(encoding="utf-8", errors="replace").splitlines()
    for index, line in enumerate(lines):
        failed = re.match(r"\s*not ok \d+ - (.+)", line)
        if failed:
            yield failed.group(1), "\n".join(part.strip() for part in lines[index + 1:index + 26])


def escape(text, title=False):
    text = text.replace("%", "%25").replace("\r", "").replace("\n", "%0A")
    return text.replace(":", "%3A").replace(",", "%2C") if title else text


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    failures = list({"junit": junit, "tap": tap}[sys.argv[1]](sys.argv[2]))
    for name, detail in failures[:LIMIT]:
        print(f"::error title={escape(name, title=True)}::{escape(detail[:1500]) or 'failed'}")
    print(f"{len(failures)} failed tests")
    for name, _ in failures[LIMIT:]:
        print(f"- {name}")


if __name__ == "__main__":
    main()
