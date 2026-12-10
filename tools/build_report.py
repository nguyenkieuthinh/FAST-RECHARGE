#!/usr/bin/env python3
"""Sinh báo cáo DOCX cho FAST-RECHARGE theo mẫu Mau bao caot.docx."""

from pathlib import Path
from docx import Document
from docx.shared import Cm, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK, WD_TAB_ALIGNMENT, WD_TAB_LEADER
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_ALIGN_VERTICAL
from docx.enum.section import WD_SECTION
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
IMG = ROOT / "docs" / "review" / "28"
OUT = ROOT / "docs" / "BAO-CAO-FAST-RECHARGE.docx"

GREEN = RGBColor(0x0B, 0x6B, 0x4F)
DARK = RGBColor(0x21, 0x21, 0x21)
GRAY = RGBColor(0x55, 0x55, 0x55)


def set_cell_shading(cell, color: str) -> None:
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:fill"), color)
    tc_pr.append(shd)


def set_repeat_table_header(row) -> None:
    tr_pr = row._tr.get_or_add_trPr()
    tbl_header = OxmlElement("w:tblHeader")
    tbl_header.set(qn("w:val"), "true")
    tr_pr.append(tbl_header)


def fix_widths(table, widths: list[float]) -> None:
    table.autofit = False
    tbl_pr = table._tbl.tblPr
    layout = OxmlElement("w:tblLayout")
    layout.set(qn("w:type"), "fixed")
    tbl_pr.append(layout)
    for row in table.rows:
        for i, width in enumerate(widths):
            row.cells[i].width = Cm(width)
    for i, width in enumerate(widths):
        table.columns[i].width = Cm(width)

def set_page_numbering(section, fmt: str, start: int) -> None:
    sect_pr = section._sectPr
    pg = sect_pr.find(qn("w:pgNumType"))
    if pg is None:
        pg = OxmlElement("w:pgNumType")
        sect_pr.append(pg)
    pg.set(qn("w:fmt"), fmt)
    pg.set(qn("w:start"), str(start))


def setup_footer(section) -> None:
    section.footer.is_linked_to_previous = False
    p = section.footer.paragraphs[0]
    p.text = ""
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    add_page_number(p)


def set_table_borders(table) -> None:
    tbl_pr = table._tbl.tblPr
    borders = OxmlElement("w:tblBorders")
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        el = OxmlElement(f"w:{edge}")
        el.set(qn("w:val"), "single")
        el.set(qn("w:sz"), "4")
        el.set(qn("w:space"), "0")
        el.set(qn("w:color"), "D9D9D9")
        borders.append(el)
    tbl_pr.append(borders)
    for row in table.rows:
        tr_pr = row._tr.get_or_add_trPr()
        cant = OxmlElement("w:cantSplit")
        tr_pr.append(cant)


def table_caption(doc: Document, text: str) -> None:
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(6)
    p.paragraph_format.space_after = Pt(3)
    r = p.add_run(text)
    r.font.name = "Times New Roman"
    r.font.size = Pt(11)
    r.italic = True
    r.font.color.rgb = RGBColor(0, 0, 0)


def add_page_number(paragraph) -> None:
    run = paragraph.add_run()
    fld_begin = OxmlElement("w:fldChar")
    fld_begin.set(qn("w:fldCharType"), "begin")
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = "PAGE"
    fld_end = OxmlElement("w:fldChar")
    fld_end.set(qn("w:fldCharType"), "end")
    run._r.append(fld_begin)
    run._r.append(instr)
    run._r.append(fld_end)


def toc_line(doc: Document, text: str, page, level: int = 1) -> None:
    p = doc.add_paragraph()
    p.paragraph_format.left_indent = Cm(0.0 if level == 1 else 0.8)
    p.paragraph_format.space_after = Pt(1.5)
    p.paragraph_format.line_spacing = 1.1
    p.paragraph_format.tab_stops.add_tab_stop(
        Cm(15.6), WD_TAB_ALIGNMENT.RIGHT, WD_TAB_LEADER.DOTS
    )
    r = p.add_run(f"{text}\t{page}")
    r.font.name = "Times New Roman"
    r.font.size = Pt(12 if level == 1 else 11.5)
    r.bold = level == 1


def add_toc(doc: Document) -> None:
    entries = [
        (1, "NHẬN XÉT CỦA GIẢNG VIÊN HƯỚNG DẪN", "i"),
        (1, "LỜI CẢM ƠN", "ii"),
        (1, "MỤC LỤC", "iii"),
        (1, "DANH MỤC CÁC TỪ VIẾT TẮT", "iv"),
        (1, "DANH MỤC HÌNH VẼ", "v"),
        (1, "DANH MỤC BẢNG", "vi"),
        (1, "MỞ ĐẦU", 1),
        (1, "I. LÝ DO CHỌN ĐỀ TÀI", 2),
        (1, "II. THIẾT KẾ GIAO DIỆN", 3),
        (2, "2.1. Sơ đồ điều hướng", 3),
        (2, "2.2. Danh sách 28 màn hình", 3),
        (2, "2.3. Quy ước thiết kế", 17),
        (1, "III. THIẾT KẾ CƠ SỞ DỮ LIỆU", 19),
        (2, "3.1. Kiến trúc dữ liệu", 19),
        (2, "3.2. Collection và trường dữ liệu", 20),
        (2, "3.3. JSON mẫu", 21),
        (2, "3.4. Firestore Security Rules", 22),
        (2, "3.5. Luồng đồng bộ dữ liệu", 22),
        (2, "3.6. Bảo mật và hạn mức", 22),
        (1, "IV. CHƯƠNG TRÌNH DEMO", 23),
        (2, "4.1. Môi trường và tài khoản", 23),
        (2, "4.2. Các chức năng demo", 23),
        (2, "4.3. Kịch bản demo", 27),
        (2, "4.4. Kết quả kiểm thử", 27),
        (1, "5. KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN", 28),
        (1, "6. TÀI LIỆU THAM KHẢO", 28),
        (1, "PHỤ LỤC A. DANH SÁCH 28 ẢNH", 28),
        (1, "PHỤ LỤC B. HƯỚNG DẪN CÀI ĐẶT", 30),
        (1, "PHỤ LỤC C. PHÂN CÔNG VÀ TÀI KHOẢN DEMO", 30),
    ]
    for level, text, page in entries:
        toc_line(doc, text, page, level)


def add_figure_list(doc: Document) -> None:
    fig_pages = [4, 4, 5, 5, 6, 6, 7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12,
                 13, 13, 14, 14, 15, 15, 16, 16, 17, 17]
    for idx, (file_name, title, _) in enumerate(SCREENS, start=1):
        name = title.split("→")[-1].strip()
        toc_line(doc, f"Hình 2.{idx}. {name}", fig_pages[idx - 1], 2)
    toc_line(doc, "Hình 3.1. Sơ đồ ERD của FAST-RECHARGE", 21, 2)


def add_table_list(doc: Document) -> None:
    entries = [
        ("Bảng 2.1. Danh sách 28 màn hình", 3),
        ("Bảng 3.1. Kiến trúc dữ liệu", 19),
        ("Bảng 3.2. Collection và trường dữ liệu", 20),
        ("Bảng 4.1. Môi trường và tài khoản", 23),
        ("Bảng 4.2. Các chức năng demo", 23),
        ("Bảng 4.3. Kết quả kiểm thử", 27),
        ("Bảng A.1. Danh sách 28 ảnh", 28),
        ("Bảng C.1. Phân công và tài khoản demo", 30),
    ]
    for text, page in entries:
        toc_line(doc, text, page, 2)

def heading(doc: Document, text: str, level: int = 1) -> None:
    p = doc.add_heading(text, level=level)
    for run in p.runs:
        run.font.name = "Times New Roman"
        run.font.color.rgb = GREEN if level == 1 else DARK
        run.font.bold = True


def para(doc: Document, text: str, bold: bool = False, italic: bool = False, size: int = 12.5,
         align=None, space_after: int = 6) -> None:
    p = doc.add_paragraph()
    run = p.add_run(text)
    run.font.name = "Times New Roman"
    run.font.size = Pt(size)
    run.bold = bold
    run.italic = italic
    if align is not None:
        p.alignment = align
    p.paragraph_format.space_after = Pt(space_after)
    p.paragraph_format.line_spacing = 1.27


def bullet(doc: Document, text: str) -> None:
    p = doc.add_paragraph(style="List Bullet")
    run = p.add_run(text)
    run.font.name = "Times New Roman"
    run.font.size = Pt(13)
    p.paragraph_format.line_spacing = 1.3


def caption(doc: Document, text: str) -> None:
    p = doc.add_paragraph()
    run = p.add_run(text)
    run.font.name = "Times New Roman"
    run.font.size = Pt(11)
    run.italic = True
    run.font.color.rgb = RGBColor(0, 0, 0)
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_after = Pt(8)


def code_block(doc: Document, text: str) -> None:
    table = doc.add_table(rows=1, cols=1)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    cell = table.cell(0, 0)
    set_cell_shading(cell, "F3F4F6")
    p = cell.paragraphs[0]
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing = 1.0
    run = p.add_run(text)
    run.font.name = "Consolas"
    run.font.size = Pt(8.5)
    run.font.color.rgb = DARK
    doc.add_paragraph().paragraph_format.space_after = Pt(2)


def make_table(doc: Document, headers: list[str], rows: list[list[str]], widths: list[float],
               caption_text: str | None = None):
    if caption_text:
        table_caption(doc, caption_text)
    table = doc.add_table(rows=1, cols=len(headers))
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    hdr = table.rows[0]
    set_repeat_table_header(hdr)
    for i, text in enumerate(headers):
        cell = hdr.cells[i]
        set_cell_shading(cell, "DAE6EF")
        cell.width = Cm(widths[i])
        p = cell.paragraphs[0]
        run = p.add_run(text)
        run.bold = True
        run.font.name = "Times New Roman"
        run.font.size = Pt(12.5)
        run.font.color.rgb = RGBColor(0, 0, 0)
    for row in rows:
        cells = table.add_row().cells
        for i, text in enumerate(row):
            cells[i].width = Cm(widths[i])
            p = cells[i].paragraphs[0]
            run = p.add_run(text)
            run.font.name = "Times New Roman"
            run.font.size = Pt(12.5)
    set_table_borders(table)
    fix_widths(table, widths)
    return table


SCREENS = [
    ("01_start.png", "1. Start / Loading → Splash",
     "Logo Fast, thanh tiến trình, tự chuyển sau khoảng 0,85 giây."),
    ("02_login.png", "2. Login → Đăng nhập",
     "Email/mật khẩu, Google, khách, quên mật khẩu, chuyển đăng ký."),
    ("03_register.png", "3. Register → Đăng ký",
     "Tên, email, mật khẩu, xác nhận mật khẩu; gửi email xác minh."),
    ("04_otp-verify-email.png", "4. OTP → Xác minh email",
     "Hướng dẫn mở hộp thư, gửi lại email, kiểm tra lại trạng thái."),
    ("05_reset-password.png", "5. Reset Password → Quên mật khẩu",
     "Nhập email để Firebase gửi liên kết đặt lại mật khẩu."),
    ("06_admin-home.png", "6. Admin Home → Trang quản trị",
     "Lối vào dashboard, quản lý trạm, duyệt đóng góp, báo lỗi, người dùng."),
    ("07_normal-user-home.png", "7. Normal User Home → Bản đồ",
     "Bản đồ, vị trí hiện tại, marker trạm, thẻ trạm gần nhất, bottom nav."),
    ("08_admin-product-list.png", "8. Admin Product List → Admin quản lý trạm",
     "Danh sách trạm, tìm kiếm, trạng thái, sửa/xóa, thêm trạm."),
    ("09_normal-user-product-list.png", "9. Normal User Product List → Danh sách trạm",
     "Danh sách kết quả, tìm theo tên/địa chỉ/nhà vận hành, mở chi tiết."),
    ("10_product-details.png", "10. Product Details → Chi tiết trạm",
     "Địa chỉ, cổng theo công suất, tiện ích, đánh giá, chỉ đường, lưu, chia sẻ."),
    ("11_cart.png", "11. Cart → Trạm đã lưu",
     "Danh sách trạm đã lưu, bỏ lưu, chuyển sang quản lý danh sách."),
    ("12_place-order.png", "12. Place Order → Gửi đóng góp trạm",
     "Form tên, địa chỉ, toạ độ, hãng, công suất, số cổng, ghi chú."),
    ("13_track-orders.png", "13. Track Orders → Đóng góp của tôi",
     "Danh sách đóng góp, trạng thái chờ duyệt/đã duyệt/từ chối, mở chi tiết."),
    ("14_order-details.png", "14. Order Details → Chi tiết đóng góp",
     "Thông tin gửi, toạ độ, trạng thái, lý do từ chối."),
    ("15_manage-address.png", "15. Manage Address → Quản lý danh sách",
     "Các danh sách đã lưu, số trạm, thêm/sửa/xóa danh sách."),
    ("16_add-address.png", "16. Add Address → Thêm danh sách",
     "Nhập tên danh sách mới, lưu vào Room và Firestore."),
    ("17_edit-address.png", "17. Edit Address → Sửa danh sách",
     "Đổi tên danh sách, đồng bộ Firestore."),
    ("18_manage-review.png", "18. Manage Review → Đánh giá của tôi",
     "Danh sách đánh giá đã viết, sửa/xóa."),
    ("19_add-review.png", "19. Add Review → Viết đánh giá",
     "Chọn số sao, bình luận; tab báo lỗi trạm."),
    ("20_edit-review.png", "20. Edit Review → Sửa đánh giá",
     "Form sửa đánh giá, cập nhật số sao và bình luận."),
    ("21_manage-product.png", "21. Manage Product → Quản lý trạm",
     "Bảng trạm đầy đủ cho admin, tìm kiếm, sửa/xóa."),
    ("22_add-product.png", "22. Add Product → Thêm trạm",
     "Form thêm trạm mới: tên, địa chỉ, toạ độ, hãng, công suất, số cổng."),
    ("23_profile.png", "23. Profile → Hồ sơ",
     "Email, vai trò, thống kê, đóng góp/đánh giá của tôi, quản trị, đăng xuất."),
    ("24_admin-dashboard.png", "24. Admin Dashboard → Tổng quan",
     "Số trạm, đóng góp, báo lỗi, người dùng; lối tắt quản trị."),
    ("25_admin-report.png", "25. Admin Report → Xử lý báo lỗi",
     "Danh sách báo lỗi, trạng thái, nhận xử lý, đánh dấu đã xử lý."),
    ("26_admin-report-filter.png", "26. Admin Report Filter → Lọc báo cáo",
     "Chọn trạng thái Mới/Đang xử lý/Đã xử lý."),
    ("27_admin-update-order.png", "27. Admin Update Order → Cập nhật đóng góp",
     "Đổi trạng thái đóng góp, nhập lý do từ chối."),
    ("28_admin-update-order-status.png", "28. Admin Update Order Status → Cập nhật báo lỗi",
     "Đổi trạng thái báo lỗi trạm."),
]


def build() -> None:
    doc = Document()
    doc.core_properties.title = "Báo cáo bài tập lớn Lập trình di động - FAST-RECHARGE"
    doc.core_properties.author = ""
    doc.core_properties.subject = "Ứng dụng tìm trạm sạc xe điện trên Android"
    doc.core_properties.keywords = "Android, Kotlin, Firebase, Firestore, trạm sạc xe điện"

    # Page setup A4
    section = doc.sections[0]
    section.page_width = Cm(21.0)
    section.page_height = Cm(29.7)
    section.top_margin = Cm(2.4)
    section.bottom_margin = Cm(2.1)
    section.left_margin = Cm(3.0)
    section.right_margin = Cm(2.0)
    section.header_distance = Cm(1.0)
    section.footer_distance = Cm(1.1)

    normal = doc.styles["Normal"]
    normal.font.name = "Times New Roman"
    normal.font.size = Pt(12.5)
    normal.font.color.rgb = RGBColor(0x19, 0x20, 0x27)
    normal.paragraph_format.line_spacing = 1.27
    normal.paragraph_format.space_after = Pt(5)
    normal.element.rPr.rFonts.set(qn("w:eastAsia"), "Times New Roman")

    for name, size, before, after in (
        ("Heading 1", 15.5, 16, 12),
        ("Heading 2", 13, 11, 5),
        ("Heading 3", 12.5, 9, 3),
    ):
        st = doc.styles[name]
        st.font.name = "Times New Roman"
        st.font.size = Pt(size)
        st.font.bold = True
        st.font.color.rgb = RGBColor(0x17, 0x3C, 0x5C)
        st.paragraph_format.space_before = Pt(before)
        st.paragraph_format.space_after = Pt(after)
        st.paragraph_format.line_spacing = 1.12

    # Cover không đánh số trang; front matter và body sẽ có footer riêng.
    section.footer.is_linked_to_previous = False

    # ---------------- Cover ----------------
    for text, size, bold in [
        ("ĐẠI HỌC ĐÀ NẴNG", 14, True),
        ("TRƯỜNG ĐẠI HỌC CÔNG NGHỆ THÔNG TIN VÀ TRUYỀN THÔNG VIỆT – HÀN", 12, True),
        ("KHOA KHOA HỌC MÁY TÍNH", 12, True),
    ]:
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run(text)
        r.font.name = "Times New Roman"; r.font.size = Pt(size); r.bold = bold
        p.paragraph_format.space_after = Pt(2)

    p = doc.add_paragraph(); p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_after = Pt(4)
    p.add_run().add_picture(str(ROOT / "docs" / "assets" / "vku-logo.png"), width=Cm(3.8))

    p = doc.add_paragraph(); p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("BÀI TẬP LỚN HỌC PHẦN"); r.bold = True; r.font.size = Pt(18); r.font.name = "Times New Roman"
    p = doc.add_paragraph(); p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("LẬP TRÌNH DI ĐỘNG"); r.bold = True; r.font.size = Pt(20); r.font.name = "Times New Roman"

    for _ in range(1):
        doc.add_paragraph()

    p = doc.add_paragraph(); p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("ĐỀ TÀI"); r.bold = True; r.font.size = Pt(14); r.font.name = "Times New Roman"
    p = doc.add_paragraph(); p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("XÂY DỰNG ỨNG DỤNG TÌM TRẠM SẠC XE ĐIỆN TRÊN ANDROID")
    r.bold = True; r.font.size = Pt(18); r.font.name = "Times New Roman"; r.font.color.rgb = GREEN
    p = doc.add_paragraph(); p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("Sản phẩm: FAST-RECHARGE · Fast Trạm Sạc Nhanh")
    r.italic = True; r.font.size = Pt(12); r.font.name = "Times New Roman"

    for _ in range(1):
        doc.add_paragraph()

    info = [
        ("Giảng viên hướng dẫn:", "NGÔ LÊ QUÂN"),
        ("Sinh viên thực hiện:", ""),
        ("", ""),
        ("", ""),
        ("Mã sinh viên:", ""),
        ("", ""),
        ("", ""),
        ("Lớp:", "24CE"),
    ]
    table = doc.add_table(rows=0, cols=2)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    for label, value in info:
        cells = table.add_row().cells
        for i, text in enumerate((label, value)):
            p = cells[i].paragraphs[0]
            r = p.add_run(text)
            r.font.name = "Times New Roman"; r.font.size = Pt(13)
            r.bold = i == 0
            p.paragraph_format.space_after = Pt(2)

    for _ in range(1):
        doc.add_paragraph()
    p = doc.add_paragraph(); p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("Đà Nẵng, tháng 12 năm 2026")
    r.font.name = "Times New Roman"; r.font.size = Pt(13); r.italic = True

    # ---------------- Front matter (roman pages) ----------------
    front = doc.add_section(WD_SECTION.NEW_PAGE)
    set_page_numbering(front, "lowerRoman", 1)
    setup_footer(front)

    heading(doc, "NHẬN XÉT CỦA GIẢNG VIÊN HƯỚNG DẪN", 1)
    for _ in range(14):
        para(doc, "................................................................................................................................", size=12)
    doc.add_page_break()

    heading(doc, "LỜI CẢM ƠN", 1)
    para(doc, "Em xin chân thành cảm ơn quý thầy cô Khoa Khoa học máy tính, Trường Đại học Công nghệ "
              "Thông tin và Truyền thông Việt – Hàn đã truyền đạt kiến thức nền tảng trong suốt học phần. "
              "Em cảm ơn giảng viên hướng dẫn đã góp ý về phạm vi, giao diện và cách kiểm thử ứng dụng.")
    para(doc, "Do thời gian và kinh nghiệm còn hạn chế, báo cáo khó tránh khỏi thiếu sót. Em mong nhận được "
              "góp ý của thầy cô để tiếp tục hoàn thiện sản phẩm.")
    doc.add_page_break()

    heading(doc, "MỤC LỤC", 1)
    add_toc(doc)
    doc.add_page_break()

    heading(doc, "DANH MỤC CÁC TỪ VIẾT TẮT", 1)
    make_table(doc,
               ["Viết tắt", "Tên đầy đủ"],
               [
                   ["API", "Application Programming Interface"],
                   ["Auth", "Authentication"],
                   ["CRUD", "Create – Read – Update – Delete"],
                   ["CSDL", "Cơ sở dữ liệu"],
                   ["ERD", "Entity Relationship Diagram"],
                   ["EVCS", "Hệ thống dữ liệu trạm sạc EVCS"],
                   ["Firestore", "Cloud Firestore của Firebase"],
                   ["GPS", "Global Positioning System"],
                   ["JSON", "JavaScript Object Notation"],
                   ["OTP", "One-Time Password / xác minh email"],
                   ["PK / FK", "Primary Key / Foreign Key"],
                   ["Room", "Thư viện cache SQLite của Android"],
                   ["SDK", "Software Development Kit"],
                   ["UI / UX", "User Interface / User Experience"],
               ],
               [3.5, 12.5])
    doc.add_page_break()

    heading(doc, "DANH MỤC HÌNH VẼ", 1)
    add_figure_list(doc)
    doc.add_page_break()

    heading(doc, "DANH MỤC BẢNG", 1)
    add_table_list(doc)

    # ---------------- Body (decimal pages, starts at 1) ----------------
    body = doc.add_section(WD_SECTION.NEW_PAGE)
    set_page_numbering(body, "decimal", 1)
    setup_footer(body)

    heading(doc, "MỞ ĐẦU", 1)
    para(doc, "Xe điện và hạ tầng trạm sạc đang phát triển nhanh tại Việt Nam. Người dùng cần một công cụ "
              "tra cứu trạm theo vị trí, công suất và loại cổng phù hợp với xe. Đề tài xây dựng ứng dụng "
              "Android FAST-RECHARGE để giải quyết nhu cầu đó.")
    para(doc, "Ứng dụng dùng bộ dữ liệu khoảng 4.540 trạm từ EVCS, hiển thị trên bản đồ, cho phép tìm kiếm, "
              "lọc, xem chi tiết, chỉ đường, lưu trạm, đánh giá và gửi đóng góp. Dữ liệu người dùng được lưu "
              "trên Firebase Authentication và Cloud Firestore; dữ liệu trạm được cache bằng Room để đọc offline.")
    para(doc, "Báo cáo gồm: lý do chọn đề tài, thiết kế giao diện, thiết kế cơ sở dữ liệu, chương trình demo, "
              "kết luận và tài liệu tham khảo. Phần phụ lục gồm danh sách ảnh, hướng dẫn cài đặt và phân công.")
    doc.add_page_break()

    # ---------------- I ----------------
    heading(doc, "I. LÝ DO CHỌN ĐỀ TÀI", 1)
    para(doc, "Xe điện đang trở thành phương tiện phổ biến tại Việt Nam. Cùng với sự gia tăng số lượng "
              "xe điện, hệ thống trạm sạc cũng mở rộng nhanh chóng với nhiều nhà vận hành như VinFast, "
              "EBOOST, EV One, Charge+, EVPay, BitCharge… Mỗi trạm có công suất, loại cổng, giờ mở cửa và "
              "cách truy cập khác nhau. Người dùng vì vậy gặp khó khăn khi cần trả lời ba câu hỏi: trạm nào "
              "gần nhất, trạm nào có cổng phù hợp với xe, và trạm đó còn hoạt động hay không.")
    para(doc, "Thông tin trạm hiện phân tán trên website của từng hãng, bản đồ, hội nhóm và ứng dụng riêng. "
              "Người dùng phải mở nhiều nguồn, dễ đến nhầm trạm đã đóng hoặc không có cổng tương thích. "
              "Việc lưu lại trạm quen, ghi chú trạm hỏng hay chia sẻ trạm cho người khác cũng chưa thuận tiện.")
    para(doc, "Từ thực tế đó, đề tài xây dựng ứng dụng Android giúp người dùng tra cứu trạm sạc trên bản đồ, "
              "tìm kiếm và lọc theo nhu cầu, xem chi tiết, chỉ đường, lưu trạm, gửi đánh giá và báo lỗi. "
              "Ứng dụng sử dụng bộ dữ liệu khoảng 4.540 trạm từ EVCS, lưu trữ cục bộ bằng Room để vẫn xem "
              "được khi mất mạng, đồng thời dùng Firebase Authentication và Cloud Firestore cho tài khoản, "
              "trạm đã lưu, đánh giá, báo lỗi và đóng góp.")
    para(doc, "Mục tiêu của đề tài gồm bốn điểm: (1) xây dựng giao diện di động thân thiện, dùng được một tay; "
              "(2) hiển thị và tìm kiếm trạm sạc trên bản đồ; (3) quản lý tài khoản, trạm đã lưu, đánh giá và "
              "đóng góp; (4) xây dựng phần quản trị để duyệt dữ liệu và xử lý báo lỗi.")
    para(doc, "Phạm vi thực hiện tập trung vào ứng dụng Android, dữ liệu trạm tĩnh có phiên bản và các chức năng "
              "người dùng – quản trị. Đề tài không làm thanh toán, đặt chỗ sạc, ví điện tử, nhắn tin thời gian thực "
              "hay ứng dụng iOS. Các phần này được nêu ở hướng phát triển.")
    para(doc, "Đối tượng sử dụng gồm người dùng xe điện cần tìm trạm và quản trị viên cần cập nhật dữ liệu trạm. "
              "Báo cáo được tổ chức theo mẫu: lý do chọn đề tài, thiết kế giao diện, thiết kế cơ sở dữ liệu, "
              "chương trình demo, kết luận và tài liệu tham khảo.")

    doc.add_page_break()

    # ---------------- II ----------------
    heading(doc, "II. THIẾT KẾ GIAO DIỆN", 1)
    para(doc, "Giao diện được xây dựng bằng Jetpack Compose theo Material 3, tông màu xanh lá làm màu chính. "
              "Ứng dụng dùng một Activity, điều hướng bằng Navigation Compose; các màn hình có trạng thái "
              "đang tải, có dữ liệu, trống và lỗi. Nội dung tiếng Việt, thao tác chính đặt ở nửa dưới màn hình "
              "để dùng một tay.")
    heading(doc, "2.1. Sơ đồ điều hướng", 2)
    para(doc, "Luồng chính của ứng dụng:")
    code_block(doc,
               "Splash → Onboarding → Đăng nhập / Đăng ký\n"
               "                              │\n"
               "                              ▼\n"
               "                 Trang chủ (Bản đồ)\n"
               "        ┌──────────────┼──────────────┬──────────────┐\n"
               "      Tìm/lọc       Đã lưu       Đóng góp       Hồ sơ\n"
               "        │              │              │              │\n"
               "   Danh sách trạm   Chi tiết trạm   Gửi đóng góp   Đánh giá của tôi\n"
               "        │              │              │              │\n"
               "   Chi tiết trạm ── Đánh giá/Báo lỗi  Đóng góp của tôi  Quản trị\n"
               "\n"
               "Quản trị: Admin Home → Dashboard → Trạm → Đóng góp → Báo lỗi → Người dùng")
    heading(doc, "2.2. Danh sách 28 màn hình", 2)
    para(doc, "Bảng dưới đây ánh xạ 28 màn của báo cáo mẫu sang ứng dụng trạm sạc. Ảnh được chụp từ app thật "
              "trên emulator, rộng 560 px và mỗi ảnh dưới 1 MP.")
    table_caption(doc, "Bảng 2.1. Danh sách 28 màn hình")
    table = doc.add_table(rows=1, cols=2)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    hdr = table.rows[0]
    set_repeat_table_header(hdr)
    for i, text in enumerate(["Màn hình", "Thiết kế"]):
        cell = hdr.cells[i]
        cell.width = Cm(7.0 if i == 0 else 9.0)
        set_cell_shading(cell, "DAE6EF")
        p = cell.paragraphs[0]
        r = p.add_run(text); r.bold = True; r.font.name = "Times New Roman"; r.font.size = Pt(12.5)

    for idx, (file_name, title, description) in enumerate(SCREENS, start=1):
        row = table.add_row()
        c0, c1 = row.cells
        c0.width = Cm(7.0); c1.width = Cm(9.0)
        c0.vertical_alignment = WD_ALIGN_VERTICAL.CENTER
        p = c0.paragraphs[0]
        r = p.add_run(title); r.bold = True; r.font.name = "Times New Roman"; r.font.size = Pt(11.5)
        p2 = c0.add_paragraph()
        r2 = p2.add_run(description); r2.font.name = "Times New Roman"; r2.font.size = Pt(10.5)
        p2.paragraph_format.space_after = Pt(2)

        p_img = c1.paragraphs[0]
        p_img.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p_img.paragraph_format.space_after = Pt(0)
        run = p_img.add_run()
        run.add_picture(str(IMG / file_name), width=Cm(4.2))
        p_cap = c1.add_paragraph()
        p_cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
        rc = p_cap.add_run(f"Hình 2.{idx}. {title.split('→')[-1].strip()}")
        rc.italic = True; rc.font.name = "Times New Roman"; rc.font.size = Pt(10.5)
        p_cap.paragraph_format.space_after = Pt(2)
    set_table_borders(table)
    fix_widths(table, [6.5, 9.5])

    heading(doc, "2.3. Quy ước thiết kế", 2)
    bullet(doc, "Màu chính xanh lá #0B6B4F; nền sáng, chữ tối, màu trạng thái dùng chip.")
    bullet(doc, "Mỗi màn có tiêu đề, nội dung, hành động chính; các hành động phụ dùng TextButton.")
    bullet(doc, "Ảnh trạm dùng marker tròn có tia sét; trạm DC màu cam, trạm AC màu xanh dương.")
    bullet(doc, "Thẻ trạm hiển thị tên, trạng thái, khoảng cách, công suất, số cổng và nút Lưu/Đi tới.")
    bullet(doc, "Các màn quản trị dùng bảng/card, có nút Thêm, Sửa, Xóa và trạng thái màu.")

    doc.add_page_break()

    # ---------------- III ----------------
    heading(doc, "III. THIẾT KẾ CƠ SỞ DỮ LIỆU", 1)
    para(doc, "Ứng dụng dùng ba tầng dữ liệu: Firebase Authentication cho tài khoản, Cloud Firestore cho dữ liệu "
              "người dùng và thay đổi trạm, Room cho cache cục bộ. Dữ liệu trạm gốc nằm trong file JSON có phiên bản "
              "đóng gói cùng ứng dụng. Cách làm này giúp mở bản đồ và tìm trạm ngay cả khi không có mạng, đồng thời "
              "vẫn đồng bộ được trạm đã lưu, đánh giá, báo lỗi và đóng góp giữa các thiết bị.")
    heading(doc, "3.1. Kiến trúc dữ liệu", 2)
    make_table(doc,
               ["Thành phần", "Vai trò"],
               [
                   ["Firebase Authentication", "Đăng nhập email/mật khẩu, Google, khách; quản lý phiên."],
                   ["Cloud Firestore", "Hồ sơ, trạm đã lưu, danh sách, đánh giá, báo lỗi, đóng góp, trạm admin sửa."],
                   ["JSON seed", "4.540 trạm EVCS, nạp lần đầu vào Room; có phiên bản để nạp lại."],
                   ["Room", "Cache trạm, danh sách đã lưu; đọc offline, giảm số lần đọc Firestore."],
                   ["Firestore Rules", "Kiểm tra quyền ở server: ai được đọc/ghi collection nào."],
               ],
               [6.0, 10.0],
               caption_text="Bảng 3.1. Kiến trúc dữ liệu")
    doc.add_page_break()
    heading(doc, "3.2. Collection và trường dữ liệu", 2)
    make_table(doc,
               ["Collection", "Trường chính", "Màn dùng"],
               [
                   ["users/{uid}", "email, displayName, role, disabled, createdAt, settings", "3,4,7,23,24,29"],
                   ["users/{uid}/saved/{stationId}", "listId, listName, addedAt", "7,11,15"],
                   ["users/{uid}/lists/{listId}", "name, createdAt", "15,16,17"],
                   ["stations/{id}", "name, address, lat, lng, operator, powers, powerPorts, ports, status, openHours, sourceUpdatedAt, source, updatedAt", "8,9,10,21,22"],
                   ["reviews/{id}", "stationId, uid, userName, stars, comment, status, createdAt", "10,18,19,20"],
                   ["reports/{id}", "stationId, uid, type, note, status, createdAt", "10,25,26,28"],
                   ["contributions/{id}", "uid, name, address, lat, lng, operator, powers, ports, note, status, reason, createdAt", "12,13,14,27"],
                   ["config/{id}", "seedVersion, minAppVersion", "1"],
               ],
               [4.6, 8.0, 3.4],
               caption_text="Bảng 3.2. Collection và trường dữ liệu")
    para(doc, "Sơ đồ quan hệ thực thể giữa các collection (chân 1..N thể hiện quan hệ một-nhiều; "
              "đường nét đứt thể hiện đóng góp được admin duyệt thành trạm):")
    p_img = doc.add_paragraph()
    p_img.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_img.add_run().add_picture(str(ROOT / "docs" / "review" / "erd-fast.png"), width=Cm(15.5))
    caption(doc, "Hình 3.1. Sơ đồ ERD của FAST-RECHARGE trên Cloud Firestore")
    heading(doc, "3.3. JSON mẫu", 2)
    para(doc, "Trạm gốc (rút gọn từ stations_seed.json):")
    code_block(doc,
               '[{"id":"st_4f1187e095","name":"Vincom Plaza Kiên Giang",\n'
               '  "address":"Lối vào tầng hầm gửi xe Vincom Plaza Kiên Giang",\n'
               '  "lat":10.003454,"lng":105.081345,"operator":"VinFast",\n'
               '  "powers":[20.0,30.0,60.0],"powerPorts":[[60.0,2],[30.0,1],[20.0,3]],\n'
               '  "ports":6,"status":"active","openHours":"24/7 • Công cộng",\n'
               '  "updatedAt":"29/6/2026","source":"evcs.vn"}]')
    para(doc, "Hồ sơ người dùng và trạm đã lưu:")
    code_block(doc,
               'users/UID: { "email":"nguoidung@example.com", "displayName":"Người dùng",\n'
               '              "role":"user", "disabled":false }\n'
               'users/UID/saved/st_4f1187e095: { "listId":"saved_default",\n'
               '              "listName":"Trạm đã lưu", "addedAt":1796480000000 }\n'
               'users/UID/lists/list_ab12: { "name":"Cơ quan", "createdAt":1796480000000 }')
    para(doc, "Đánh giá, báo lỗi, đóng góp:")
    code_block(doc,
               'reviews/R1: { "stationId":"st_4f1187e095", "uid":"UID", "userName":"Người dùng",\n'
               '             "stars":5, "comment":"Trạm sạch, dễ tìm", "createdAt":1796480000000 }\n'
               'reports/R2: { "stationId":"st_4f1187e095", "uid":"UID", "type":"Trạm hỏng",\n'
               '             "note":"Cổng 2 không nhận", "status":"new", "createdAt":1796480000000 }\n'
               'contributions/C1: { "uid":"UID", "name":"Trạm mới", "address":"Đà Nẵng",\n'
               '             "lat":16.05, "lng":108.20, "operator":"VinFast", "powers":"60",\n'
               '             "ports":4, "status":"pending", "reason":"", "createdAt":1796480000000 }')
    heading(doc, "3.4. Firestore Security Rules", 2)
    para(doc, "Rules kiểm tra quyền ở server, không tin vào việc ẩn nút trên app:")
    code_block(doc,
               'function signedIn() { return request.auth != null; }\n'
               'function isAdmin() { return signedIn() &&\n'
               '  get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == "admin"; }\n\n'
               'match /users/{uid} {\n'
               '  allow read: if signedIn() && (request.auth.uid == uid || isAdmin());\n'
               '  allow create: if signedIn() && request.auth.uid == uid;\n'
               '  allow update: if signedIn() && (request.auth.uid == uid || isAdmin());\n'
               '  match /saved/{stationId} { allow read, write: if request.auth.uid == uid; }\n'
               '  match /lists/{listId} { allow read, write: if request.auth.uid == uid; }\n'
               '}\n'
               'match /stations/{id} { allow read: if true; allow write: if isAdmin(); }\n'
               'match /reviews/{id} {\n'
               '  allow read: if true;\n'
               '  allow create: if signedIn() && request.resource.data.uid == request.auth.uid;\n'
               '  allow update, delete: if isAdmin() || resource.data.uid == request.auth.uid;\n'
               '}\n'
               'match /reports/{id} {\n'
               '  allow read: if signedIn() && (isAdmin() || resource.data.uid == request.auth.uid);\n'
               '  allow create: if signedIn() && request.resource.data.uid == request.auth.uid;\n'
               '  allow update, delete: if isAdmin();\n'
               '}\n'
               'match /contributions/{id} {\n'
               '  allow read: if signedIn() && (isAdmin() || resource.data.uid == request.auth.uid);\n'
               '  allow create: if signedIn() && request.resource.data.uid == request.auth.uid;\n'
               '  allow update, delete: if isAdmin();\n'
               '}')
    heading(doc, "3.5. Luồng đồng bộ dữ liệu", 2)
    bullet(doc, "Mở app: nạp stations_seed.json vào Room nếu phiên bản seed thay đổi.")
    bullet(doc, "Bản đồ và tìm kiếm đọc từ Room; không cần gọi Firestore cho từng trạm.")
    bullet(doc, "Đăng nhập: đọc users/{uid} và users/{uid}/saved, lists để gộp vào Room.")
    bullet(doc, "Lưu/bỏ lưu, đánh giá, báo lỗi, đóng góp: ghi Firestore; Room cập nhật ngay để UI phản hồi.")
    bullet(doc, "Admin sửa trạm: ghi stations/{id} với updatedAt; lần mở app sau, client kéo các bản ghi mới hơn mốc đồng bộ.")
    heading(doc, "3.6. Bảo mật và hạn mức", 2)
    para(doc, "Ứng dụng không dùng Cloud Storage nên không cần gói Blaze. Ảnh trạm (nếu có) dùng URL. "
              "Firestore free tier đủ cho demo: khoảng 50.000 lượt đọc/ngày và 20.000 lượt ghi/ngày. "
              "Dữ liệu 4.540 trạm không đọc toàn bộ mỗi lần mở app nhờ seed JSON và Room.")

    doc.add_page_break()

    # ---------------- IV ----------------
    heading(doc, "IV. CHƯƠNG TRÌNH DEMO", 1)
    para(doc, "Ứng dụng đã build và chạy trên emulator Android 17 (1080×2400). Tài khoản demo có vai trò admin "
              "để mở cả phần người dùng và phần quản trị.")
    heading(doc, "4.1. Môi trường và tài khoản", 2)
    make_table(doc,
               ["Mục", "Giá trị"],
               [
                   ["Thiết bị", "Emulator Phone_Play, Android 17, RAM 2 GB"],
                   ["Tài khoản", "fasttest213037@gmail.com / 123456 (role admin)"],
                   ["Firebase", "vku-laptrinhdidong-email-auth"],
                   ["Dữ liệu", "4.540 trạm seed + trạm admin thêm"],
                   ["Build", "./gradlew :app:assembleDebug"],
               ],
               [5.0, 11.0],
               caption_text="Bảng 4.1. Môi trường và tài khoản")
    heading(doc, "4.2. Các chức năng demo", 2)
    demo = [
        ("03_dang-nhap.png", "Đăng nhập", "Email/mật khẩu, Google, khách."),
        ("08_ban-do.png", "Bản đồ", "Vị trí, marker, thẻ trạm, chỉ đường."),
        ("09_tim-kiem-loc.png", "Tìm kiếm & lọc", "Từ khóa, DC, hãng, bán kính, công suất."),
        ("11_chi-tiet-tram.png", "Chi tiết trạm", "Cổng, công suất, đánh giá, lưu, chia sẻ."),
        ("12_da-luu.png", "Trạm đã lưu", "Danh sách, bỏ lưu, quản lý danh sách."),
        ("13_dong-gop.png", "Gửi đóng góp", "Form trạm mới, GPS, validate."),
        ("15_viet-danh-gia.png", "Đánh giá", "5 sao, bình luận, báo lỗi."),
        ("20_admin-duyet.png", "Duyệt đóng góp", "Admin duyệt/từ chối."),
        ("21_admin-bao-loi.png", "Xử lý báo lỗi", "Nhận xử lý, đã xử lý."),
        ("22_admin-nguoi-dung.png", "Người dùng", "Đổi role, khóa/mở khóa."),
    ]
    table_caption(doc, "Bảng 4.2. Các chức năng demo")
    table = doc.add_table(rows=1, cols=3)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    for i, text in enumerate(["Chức năng", "Ảnh", "Mô tả"]):
        cell = table.rows[0].cells[i]
        cell.width = Cm(4.0 if i == 0 else (4.8 if i == 1 else 7.2))
        set_cell_shading(cell, "DAE6EF")
        r = cell.paragraphs[0].add_run(text); r.bold = True; r.font.name = "Times New Roman"; r.font.size = Pt(12.5)
    for file_name, name, note in demo:
        cells = table.add_row().cells
        widths = [4.0, 4.8, 7.2]
        for i in range(3):
            cells[i].width = Cm(widths[i])
        p = cells[0].paragraphs[0]
        r = p.add_run(name); r.bold = True; r.font.name = "Times New Roman"; r.font.size = Pt(11.5)
        p_img = cells[1].paragraphs[0]
        p_img.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p_img.add_run().add_picture(str(ROOT / "docs" / "review" / file_name), width=Cm(3.6))
        p_note = cells[2].paragraphs[0]
        rn = p_note.add_run(note); rn.font.name = "Times New Roman"; rn.font.size = Pt(11)
    set_table_borders(table)
    fix_widths(table, [3.4, 4.8, 7.8])

    heading(doc, "4.3. Kịch bản demo", 2)
    steps = [
        "Mở app → Splash → Onboarding → Đăng nhập bằng tài khoản demo.",
        "Vào Bản đồ, bật vị trí, xem thẻ trạm gần nhất; mở Tìm kiếm & lọc, chọn DC + hãng + bán kính.",
        "Mở chi tiết trạm, xem cổng/công suất, bấm Chỉ đường và Chia sẻ.",
        "Lưu trạm; vào Đã lưu kiểm tra; tạo/đổi tên/xóa danh sách.",
        "Gửi đóng góp trạm mới; vào Đóng góp của tôi xem trạng thái chờ duyệt.",
        "Viết đánh giá 5 sao; sửa/xóa trong Đánh giá của tôi; gửi báo lỗi trạm.",
        "Đăng nhập admin: duyệt đóng góp, xử lý báo lỗi, thêm/sửa/xóa trạm, đổi role người dùng.",
        "Mở khóa học/airplane mode: danh sách trạm vẫn đọc từ Room.",
    ]
    for i, text in enumerate(steps, 1):
        p = doc.add_paragraph(style="List Number")
        r = p.add_run(text); r.font.name = "Times New Roman"; r.font.size = Pt(12.5)
        p.paragraph_format.line_spacing = 1.3

    heading(doc, "4.4. Kết quả kiểm thử", 2)
    make_table(doc,
               ["Hạng mục", "Kết quả"],
               [
                   ["Màn hình theo mẫu", "28/28 có ảnh"],
                   ["Màn phát sinh", "+4 (Onboarding, Tìm kiếm, Sửa trạm, Người dùng)"],
                   ["Tổng đầu mục giao diện", "32, đã có ảnh"],
                   ["Nhóm tính năng đã test", "28"],
                   ["Có code chưa test", "7 (Google, xóa tài khoản, reset link, đa thiết bị, sửa trạm, xóa danh sách, onboarding next)"],
                   ["Chưa có", "7 nhóm (lọc nâng cao, chọn bản đồ, cài đặt, thông báo, xe, CSV/KML, biểu đồ/audit)"],
                   ["Firestore", "Rules đã deploy, không có PERMISSION_DENIED"],
                   ["Build/Lint", "assembleDebug + lintDebug đều pass"],
               ],
               [6.0, 10.0],
               caption_text="Bảng 4.3. Kết quả kiểm thử")
    para(doc, "Video demo: (dán link video demo sau khi quay). Mã nguồn: "
              "https://github.com/nguyenkieuthinh/FAST-RECHARGE.", italic=True, size=10)

    doc.add_page_break()

    # ---------------- 5 ----------------
    heading(doc, "5. KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN", 1)
    para(doc, "Đề tài đã xây dựng được ứng dụng Android tìm trạm sạc xe điện với các chức năng cốt lõi: bản đồ, "
              "tìm kiếm/lọc, chi tiết trạm, chỉ đường, lưu trạm, đánh giá, báo lỗi, đóng góp và phần quản trị. "
              "Ứng dụng dùng dữ liệu 4.540 trạm, cache bằng Room để đọc offline, đồng bộ dữ liệu người dùng bằng "
              "Firebase Authentication và Cloud Firestore.")
    para(doc, "Hạn chế hiện tại: bộ lọc chưa có đủ bán kính/loại cổng/khoảng công suất; đóng góp nhập toạ độ hoặc "
              "lấy GPS, chưa chọn trực tiếp trên bản đồ; chưa có thông báo đẩy, xe của tôi, biểu đồ thống kê, "
              "nhập CSV/KML; đăng nhập Google và đồng bộ đa thiết bị chưa được kiểm thử trong môi trường đồ án.")
    para(doc, "Hướng phát triển: bổ sung chọn vị trí trên bản đồ, lọc theo loại cổng và bán kính, thông báo trạng thái "
              "trạm, quản lý xe, biểu đồ thống kê, nhập dữ liệu CSV/KML, đăng nhập Google, đồng bộ nhiều thiết bị và "
              "phiên bản iOS. Về lâu dài có thể thêm trạng thái cổng thời gian thực và đặt chỗ sạc.")

    # ---------------- 6 ----------------
    heading(doc, "6. TÀI LIỆU THAM KHẢO", 1)
    refs = [
        "Android Developers. Jetpack Compose, Navigation, Room. https://developer.android.com",
        "Firebase. Authentication và Cloud Firestore. https://firebase.google.com/docs",
        "MapLibre Android SDK. https://maplibre.org",
        "Công ty Cổ phần EVCS. Dữ liệu trạm sạc. https://evcs.vn",
        "Kotlin. Ngôn ngữ lập trình. https://kotlinlang.org",
        "Mẫu báo cáo bài tập lớn Lập trình di động, Khoa Khoa học máy tính, Trường ĐH CNTT & TT Việt – Hàn.",
    ]
    for ref in refs:
        p = doc.add_paragraph(style="List Bullet")
        r = p.add_run(ref); r.font.name = "Times New Roman"; r.font.size = Pt(12)

    # ---------------- Appendix ----------------
    heading(doc, "PHỤ LỤC A. DANH SÁCH 28 ẢNH", 1)
    rows = [[str(i), title, f"docs/review/28/{file}"] for i, (file, title, _) in enumerate(SCREENS, 1)]
    make_table(doc, ["STT", "Màn", "Tệp ảnh"], rows, [1.2, 9.0, 5.8],
               caption_text="Bảng A.1. Danh sách 28 ảnh")

    heading(doc, "PHỤ LỤC B. HƯỚNG DẪN CÀI ĐẶT", 1)
    for text in [
        "Mở project bằng Android Studio; đặt app/google-services.json.",
        "Bật Authentication Email/Password + Google; tạo Firestore.",
        "Deploy rules: firebase deploy --only firestore:rules.",
        "Build: ./gradlew :app:assembleDebug; cài APK lên máy/emulator.",
        "Cấp admin: Firestore → users/{uid} → role = \"admin\".",
        "Chạy emulator nhẹ: ./scripts/emu.sh start; chụp ảnh: ./scripts/shot.sh ten-anh.",
    ]:
        p = doc.add_paragraph(style="List Number")
        r = p.add_run(text); r.font.name = "Times New Roman"; r.font.size = Pt(12)

    heading(doc, "PHỤ LỤC C. PHÂN CÔNG VÀ TÀI KHOẢN DEMO", 1)
    make_table(doc,
               ["Mục", "Nội dung"],
               [
                   ["Sinh viên thực hiện", "Nhóm sinh viên (3 người)"],
                   ["Phạm vi", "Toàn bộ ứng dụng Android, Firebase, báo cáo và ảnh demo"],
                   ["Tài khoản demo", "fasttest213037@gmail.com / 123456 (role admin)"],
                   ["Mã nguồn", "https://github.com/nguyenkieuthinh/FAST-RECHARGE"],
               ],
               [5.0, 11.0],
               caption_text="Bảng C.1. Phân công và tài khoản demo")

    doc.save(OUT)
    print(f"Đã tạo: {OUT}")


if __name__ == "__main__":
    build()
