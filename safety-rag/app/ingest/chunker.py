
import re

# 正式条款：例如 3.1.3 安全管理保证项目……
CLAUSE_PATTERN = re.compile(r"^(\d+\.\d+\.\d+)\s+(.+)$")

# 分节：例如 3.1 安全管理
SECTION_PATTERN = re.compile(r"^(\d+\.\d+)\s+(.+)$")

# 章节：例如 3 检查评定项目
CHAPTER_PATTERN = re.compile(r"^(\d+)\s+(.+)$")

CHAPTER_TITLES = {
    "总则",
    "术语",
    "检查评定项目",
    "检查评分方法",
    "检查评定等级",
}

# 检查项目：例如 1 安全生产责任制
ITEM_PATTERN = re.compile(r"^(\d+)\s+(.+)$")

# 具体规定：例如 1）工程项目部应……
SUBITEM_PATTERN = re.compile(r"^(\d+)\s*[）)]\s*(.*)$")


def _clean_line(line: str) -> str:
    """清理单行文本中的多余空白。"""
    return re.sub(r"\s+", " ", line).strip()

LINE_END_MARKS = ("。", "；", ";", "！", "!", "？", "?", "：", ":")

def _is_structure_line(line: str) -> bool:
    """
    判断一行是否属于条款、章节或编号项目等结构行。
    结构行必须保留边界，不能与相邻正文合并。
    """
    patterns = (
        CLAUSE_PATTERN,
        SECTION_PATTERN,
        CHAPTER_PATTERN,
        ITEM_PATTERN,
        SUBITEM_PATTERN,
    )

    return any(re.match(pattern, line) for pattern in patterns)



def _merge_wrapped_lines(lines: list[str]) -> list[str]:
    """
    合并 PDF 文本提取时被物理换行拆开的普通正文。

    规则：
    1. 条款、章节、检查项目编号独立保留。
    2. 子项编号保留，但允许子项正文继续合并。
    3. 上一行没有明显结束标点时，尝试与下一行拼接。
    4. 空行和纯数字页码会打断合并。
    """
    merged = []
    can_merge = False

    for raw_line in lines:
        line = raw_line.strip()

        if not line:
            can_merge = False
            continue

        # 纯数字页码作为边界
        if re.fullmatch(r"\d+", line):
            merged.append(line)
            can_merge = False
            continue

        # 子项编号：保留编号，但允许后续正文续接
        subitem_match = SUBITEM_PATTERN.match(line)
        if subitem_match:
            merged.append(line)
            can_merge = True
            continue

        # 条款、章节、检查项目等结构行不能合并
        if (
                CLAUSE_PATTERN.match(line)
                or SECTION_PATTERN.match(line)
                or CHAPTER_PATTERN.match(line)
                or ITEM_PATTERN.match(line)
        ):
            merged.append(line)
            can_merge = False
            continue

        # 没有可合并的上一行
        if not merged or not can_merge:
            merged.append(line)
            can_merge = True
            continue

        previous = merged[-1]

        if previous.endswith(LINE_END_MARKS):
            merged.append(line)
        else:
            merged[-1] = previous + line

        can_merge = True

    return merged


def chunk_pages(pages: list[dict]) -> list[dict]:
    """
    将 PDF 解析结果切分为正文 Chunk。

    pages 中每一项需要包含：
    {
        "pdf_page": 9,
        "printed_page": 7,
        "text": "..."
    }

    以正式条款和检查项目为边界。
    支持条款、检查项目跨 PDF 页面。
    """

    chunks = []

    chapter = None
    section = None
    current_clause = None
    current_item = None

    def make_chunk(
            content_type: str,
            content: str,
            pdf_start: int,
            pdf_end: int,
            printed_start: int,
            printed_end: int,
            item_no: str | None = None,
            item_name: str | None = None,
    ):
        """构造统一的 Chunk 数据结构。"""
        if not content.strip():
            return

        chunks.append({
            "document_name": "建筑施工安全检查标准",
            "standard_code": "JGJ59-2011",
            "chapter": chapter,
            "section": section,
            "clause_no": current_clause["clause_no"],
            "clause_title": current_clause["clause_title"],
            "item_no": item_no,
            "item_name": item_name,
            "content_type": content_type,
            "pdf_page_start": pdf_start,
            "pdf_page_end": pdf_end,
            "printed_page_start": printed_start,
            "printed_page_end": printed_end,
            "content": content.strip(),
        })

    def flush_item():
        """保存当前检查项目。"""
        nonlocal current_item

        if current_item is None:
            return

        make_chunk(
            content_type="clause_item",
            content="\n".join(current_item["lines"]),
            pdf_start=current_item["pdf_page_start"],
            pdf_end=current_item["pdf_page_end"],
            printed_start=current_item["printed_page_start"],
            printed_end=current_item["printed_page_end"],
            item_no=current_item["item_no"],
            item_name=current_item["item_name"],
        )

        current_clause["item_count"] += 1

        current_item = None

    def flush_clause():
        """结束当前条款，保存剩余内容。"""
        nonlocal current_clause

        if current_clause is None:
            return

        flush_item()

        # 普通条款没有检查项目时，也必须生成 Chunk
        if current_clause["item_count"] == 0:
            content = (
                f"{current_clause['clause_no']} "
                f"{current_clause['clause_title']}"
            )

            if current_clause["intro_lines"]:
                content += "\n" + "\n".join(
                    current_clause["intro_lines"]
                )

            make_chunk(
                content_type="clause",
                content=content,
                pdf_start=current_clause["intro_pdf_start"],
                pdf_end=current_clause["intro_pdf_end"],
                printed_start=current_clause["intro_printed_start"],
                printed_end=current_clause["intro_printed_end"],
            )

        # 有检查项目时，保存检查项目之前的说明内容
        elif current_clause["intro_lines"]:
            make_chunk(
                content_type="clause",
                content="\n".join(current_clause["intro_lines"]),
                pdf_start=current_clause["intro_pdf_start"],
                pdf_end=current_clause["intro_pdf_end"],
                printed_start=current_clause["intro_printed_start"],
                printed_end=current_clause["intro_printed_end"],
            )

        current_clause = None

    def add_intro(line: str, pdf_page: int, printed_page: int):
        """将普通条款内容追加到说明文本。"""
        current_clause["intro_lines"].append(line)

        if current_clause["intro_pdf_start"] is None:
            current_clause["intro_pdf_start"] = pdf_page
            current_clause["intro_printed_start"] = printed_page

        current_clause["intro_pdf_end"] = pdf_page
        current_clause["intro_printed_end"] = printed_page

    # 逐页处理，但不在换页时清空章节、条款状态
    for page in pages:
        pdf_page = page["pdf_page"]

        # 当前 JGJ59-2011 PDF 正文范围
        if not 7 <= pdf_page <= 36:
            continue

        printed_page = page["printed_page"]

        # 合并 PDF 提取时被物理换行拆开的普通正文
        lines = _merge_wrapped_lines(page["text"].splitlines())

        for raw_line in lines:
            line = _clean_line(raw_line)

            if not line:
                continue

            # 删除 PDF 提取出来的独立印刷页码
            # 例如 PDF 第 10 页正文顶部的数字 8
            if re.fullmatch(r"\d+", line):
                continue

            # 1. 正式条款，例如 3.1.3
            clause_match = CLAUSE_PATTERN.match(line)

            if clause_match:
                flush_clause()

                current_clause = {
                    "clause_no": clause_match.group(1),
                    "clause_title": clause_match.group(2),
                    "intro_lines": [],
                    "intro_pdf_start": pdf_page,
                    "intro_pdf_end": pdf_page,
                    "intro_printed_start": printed_page,
                    "intro_printed_end": printed_page,
                    "item_count": 0,
                }
                continue

            # 2. 分节，例如 3.1 安全管理
            section_match = SECTION_PATTERN.match(line)

            if section_match:
                flush_clause()

                section = f"{section_match.group(1)} {section_match.group(2)}"
                continue

            # 3. 章节，例如 3 检查评定项目
            chapter_match = CHAPTER_PATTERN.match(line)

            if chapter_match:
                chapter_title = chapter_match.group(2).replace(" ", "")

                if chapter_title in CHAPTER_TITLES:
                    flush_clause()

                    chapter = f"{chapter_match.group(1)} {chapter_title}"
                    section = None

                    continue

            # 尚未进入正式条款，跳过前言、目录等非正文内容
            if current_clause is None:
                continue

            # 4. 检查项目，例如 1 安全生产责任制
            # 必须在识别具体规定之后判断，避免把 1）误认为检查项目
            item_match = ITEM_PATTERN.match(line)

            if item_match and not SUBITEM_PATTERN.match(line):
                flush_item()

                # 如果检查项目之前有独立说明，先保存说明
                # 这些内容不能因为后面出现检查项目而丢失
                current_item = {
                    "item_no": item_match.group(1),
                    "item_name": item_match.group(2),
                    "lines": [
                        f"{item_match.group(1)} {item_match.group(2)}"
                    ],
                    "pdf_page_start": pdf_page,
                    "pdf_page_end": pdf_page,
                    "printed_page_start": printed_page,
                    "printed_page_end": printed_page,
                }
                continue

            # 5. 具体规定或普通续行
            if current_item is not None:
                current_item["lines"].append(line)
                current_item["pdf_page_end"] = pdf_page
                current_item["printed_page_end"] = printed_page
            else:
                add_intro(line, pdf_page, printed_page)

    # 处理 PDF 最后一页尚未结束的条款
    flush_clause()

    return chunks
