import json
import time
import requests

from collections import deque
from pathlib import Path
from urllib.parse import urljoin, urlparse, urldefrag
from urllib.robotparser import RobotFileParser
from bs4 import BeautifulSoup


BASE_DIR = Path(__file__).resolve().parent.parent
OUTPUT_FILE = BASE_DIR / "data" / "raw" / "pages.json"

USER_AGENT = "FoodDeliveryStudentCrawler/1.0"
MAX_PAGES = 30
REQUEST_DELAY = 2


class SiteCrawler:

    def __init__(self, start_url):
        self.start_url = start_url
        self.domain = urlparse(start_url).netloc
        self.session = requests.Session()
        self.session.headers.update({"User-Agent": USER_AGENT})
        self.visited = set()
        self.results = []
        self.robot_parser = RobotFileParser()

    def check_robots(self):
        robots_url = f"{urlparse(self.start_url).scheme}://{self.domain}/robots.txt"

        try:
            response = self.session.get(robots_url, timeout=15)

            if response.status_code != 200:
                print("Khong the xac nhan robots.txt. Dung crawler.")
                return False

            self.robot_parser.parse(response.text.splitlines())
            return True

        except requests.RequestException:
            print("Khong doc duoc robots.txt.")
            return False

    def allowed(self, url):
        return self.robot_parser.can_fetch(USER_AGENT, url)

    def normalize_url(self, url):
        url, _ = urldefrag(url)
        parsed = urlparse(url)

        if parsed.scheme not in ("http", "https"):
            return None

        if parsed.netloc != self.domain:
            return None

        return url

    def extract_page(self, url):
        if not self.allowed(url):
            print("Bo qua URL khong duoc robots.txt cho phep:", url)
            return []

        try:
            response = self.session.get(url, timeout=20)

            if response.status_code in (403, 429):
                print("Website tu choi truy cap. Dung crawler.")
                return []

            response.raise_for_status()

            content_type = response.headers.get("Content-Type", "")
            if "text/html" not in content_type:
                return []

            soup = BeautifulSoup(response.text, "html.parser")

            title = soup.title.get_text(strip=True) if soup.title else ""

            description_tag = soup.find(
                "meta", attrs={"name": "description"}
            )
            description = (
                description_tag.get("content", "")
                if description_tag else ""
            )

            for tag in soup(["script", "style", "noscript"]):
                tag.decompose()

            text = soup.get_text(" ", strip=True)

            links = []
            for tag in soup.find_all("a", href=True):
                absolute_url = self.normalize_url(
                    urljoin(url, tag["href"])
                )

                if absolute_url:
                    links.append(absolute_url)

            return {
                "url": url,
                "title": title,
                "description": description,
                "text": text,
                "links": list(set(links))
            }

        except requests.RequestException as error:
            print("Loi:", url, error)
            return []

    def crawl(self):
        if not self.check_robots():
            return

        queue = deque([self.start_url])

        while queue and len(self.visited) < MAX_PAGES:
            url = queue.popleft()

            if url in self.visited:
                continue

            self.visited.add(url)
            print(f"[{len(self.visited)}/{MAX_PAGES}] {url}")

            result = self.extract_page(url)

            if not result:
                continue

            self.results.append(result)

            for link in result["links"]:
                if link not in self.visited:
                    queue.append(link)

            time.sleep(REQUEST_DELAY)

        OUTPUT_FILE.parent.mkdir(parents=True, exist_ok=True)

        with OUTPUT_FILE.open("w", encoding="utf-8") as file:
            json.dump(self.results, file, ensure_ascii=False, indent=2)

        print(f"\nHoan thanh: {len(self.results)} trang.")
        print("Du lieu:", OUTPUT_FILE)


if __name__ == "__main__":
    url = input("Nhap URL goc: ").strip()

    if not url.startswith(("http://", "https://")):
        print("URL khong hop le.")
    else:
        SiteCrawler(url).crawl()
