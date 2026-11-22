#!/usr/bin/env python3
"""Generate :designsystem strings.xml (vi source + en) from docs/design-system/localization.json.

Usage: python3 tools/generate_strings.py <path/to/localization.json>
Generated files must not be edited by hand (CODING_RULES §1). Keys marked "Sau 1.0.0" are skipped.
ICU placeholders {name} become positional %N$s (order of first appearance in the vi text, shared with en).
English "TBD" falls back to the Vietnamese text. Vietnamese "TBD" uses VI_GAPS below until Product fills them.
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "designsystem" / "src" / "main" / "res"

# TODO(design): copy gaps — move these into localization.json, then delete this table.
VI_GAPS = {
    "onb_display_name_label": "Tên hiển thị",
    "auth_title_upgrade": "Tạo tài khoản",
    "trf_title_create": "Tạo trip",
    "trf_title_edit": "Sửa trip",
    "trf_field_start_date": "Ngày bắt đầu",
    "trf_field_end_date": "Ngày kết thúc",
    "trf_moved_to_wishlist": "Các địa điểm nằm ngoài ngày đi mới đã chuyển về Wishlist",
    "trf_save": "Lưu",
    "iti_budget_missing_fx": "Chưa tính các khoản thiếu tỉ giá",
    "plc_save": "Lưu",
    "psr_save": "Lưu",
    "psr_delete_budget_confirm": "Xoá mục ngân sách này?",
    "mem_placeholder_label": "placeholder",
    "mem_remove": "Xoá khỏi trip",
    "mem_unassign": "Gỡ gán",
    "mem_merge": "Gộp vào thành viên…",
    "mem_nickname": "Biệt danh trong trip",
    "his_empty": "Chưa có hoạt động nào",
    "prf_display_name": "Tên hiển thị",
    "prf_logout_this_device": "Đăng xuất khỏi máy này",
    "prf_logout_all_devices": "Đăng xuất khỏi mọi thiết bị",
    "prf_export_data": "Xuất dữ liệu",
    "prf_delete_account": "Xoá tài khoản",
    "syn_edit": "Sửa",
    "syn_discard": "Huỷ",
    "syn_empty": "Mọi thay đổi đã được đồng bộ",
    "cal_empty": "Chưa có chuyến đi sắp tới",
    "ext_unmark": "Huỷ đánh dấu",
    "ext_plan_provisional": "tạm tính",
    "exf_fx_rate": "Tỉ giá",
    "exf_payers": "Người trả",
    "exf_participants": "Người chia",
    "exf_note": "Ghi chú",
    "exf_save": "Lưu",
    "exd_payers": "Người trả",
    "exd_splits": "Cách chia",
    "exd_revisions": "Lịch sử sửa",
    "exd_edit": "Sửa",
    "exd_delete": "Xoá",
    "exd_delete_confirm": "Xoá khoản chi này? Không khôi phục được.",
    "sta_title": "Thống kê & xuất báo cáo",
    "sta_export_pdf": "Xuất PDF",
    "sta_export_csv": "Xuất CSV",
    "sta_pdf_generating": "Đang tạo PDF…",
    "sta_pdf_ready": "PDF đã sẵn sàng, link có hiệu lực 24 giờ",
    "bal_member_owed": "{name} đang được nợ",
    "bal_member_owes": "{name} đang nợ",
    "bal_item_row": "{title}, {date}",
    "bal_settlement_row": "Tất toán với {name}",
    "bal_empty": "Chưa có khoản chi nào liên quan",
    "tse_end_pending_warning": "Bạn còn khoản chi chưa đồng bộ. Kết thúc bây giờ thì các khoản đó có thể bị từ chối.",
    "tse_archive": "Lưu trữ trip",
    "tse_delete": "Xoá trip",
    "tse_delete_type_title": "Gõ lại tên trip để xác nhận xoá",
    "tse_fx_rates": "Tỉ giá",
    "tse_leave": "Rời trip",
    "tse_transfer_owner": "Chuyển quyền Owner",
    "tse_edit_trip": "Sửa",
}

ARG = re.compile(r"\{([a-zA-Z_]+)\}")
PLURAL = re.compile(r"^\{(\w+), plural, =0 \{(.*?)\} other \{(.*)\}\}$", re.S)


def escape(text: str, has_args: bool) -> str:
    text = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    text = text.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"').replace("\n", "\\n")
    if has_args:
        text = text.replace("%", "%%")
    if text.startswith(("@", "?")):
        text = "\\" + text
    return text


def convert(text: str, order: list) -> str:
    return ARG.sub(lambda m: f"%{order.index(m.group(1)) + 1}$s", text)


def render(key: str, vi: str, en: str):
    """Return (vi_xml, en_xml) lines for one key."""
    plural = PLURAL.match(vi)
    if plural:
        # ICU "=0 / other": a plain string for zero plus a <plurals> for the rest; # → %1$d.
        _, zero_vi, other_vi = plural.groups()
        en_match = PLURAL.match(en)
        zero_en, other_en = (en_match.group(2), en_match.group(3)) if en_match else (zero_vi, other_vi)
        def block(zero, other):
            return (
                f'    <string name="{key}_zero">{escape(zero, False)}</string>\n'
                f'    <plurals name="{key}">\n'
                f'        <item quantity="one">{escape(other, True).replace("#", "%1$d")}</item>\n'
                f'        <item quantity="other">{escape(other, True).replace("#", "%1$d")}</item>\n'
                f"    </plurals>\n"
            )
        return block(zero_vi, other_vi), block(zero_en, other_en)

    order = []
    for name in ARG.findall(vi):
        if name not in order:
            order.append(name)
    for name in ARG.findall(en):
        if name not in order:
            order.append(name)
    has_args = bool(order)
    attrs = ' formatted="false"' if (not has_args and "%" in vi + en) else ""

    def line(text):
        return f'    <string name="{key}"{attrs}>{escape(convert(text, order), has_args) if not has_args else convert(escape(text, True), order)}</string>\n'

    return line(vi), line(en)


def main(source: Path):
    data = json.loads(source.read_text(encoding="utf-8"))["strings"]
    vi_out, en_out = [], []
    for key, entry in data.items():
        if entry.get("release") == "Sau 1.0.0":
            continue
        vi = entry.get("vi", "TBD")
        if vi == "TBD":
            vi = VI_GAPS.get(key, key)
        en = entry.get("en", "TBD")
        if en == "TBD":
            en = vi
        vi_line, en_line = render(key, vi, en)
        vi_out.append(vi_line)
        en_out.append(en_line)

    header = (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<!-- GENERATED by tools/generate_strings.py from docs/design-system/localization.json. Do not edit. -->\n"
        "<resources>\n"
    )
    (RES / "values").mkdir(parents=True, exist_ok=True)
    (RES / "values-en").mkdir(parents=True, exist_ok=True)
    (RES / "values" / "strings.xml").write_text(header + "".join(vi_out) + "</resources>\n", encoding="utf-8")
    (RES / "values-en" / "strings.xml").write_text(header + "".join(en_out) + "</resources>\n", encoding="utf-8")
    print(f"wrote {len(vi_out)} keys")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
