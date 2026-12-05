"""Self-check cuc bo cho pn532_rfid.py va rfid_cards.json tren PC Python."""

import os
import tempfile
import unittest
from pathlib import Path

from pn532_rfid import (
    BinRFID,
    PN532UART,
    build_frame,
    default_uart_config,
    parse_passive_target,
)

HERE = Path(__file__).resolve().parent


def _pn532_reply(cmd_code, payload=b""):
    body = bytes([0xD5, (cmd_code + 1) & 0xFF]) + bytes(payload)
    length = len(body)
    lcs = (-length) & 0xFF
    dcs = (-sum(body)) & 0xFF
    return b"\x00\x00\xFF\x00\xFF\x00" + bytes([0x00, 0x00, 0xFF, length, lcs]) + body + bytes([dcs, 0x00])


class FakeUART:
    def __init__(self, responses):
        self.responses = list(responses)
        self.rx = bytearray()

    def any(self):
        return len(self.rx)

    def read(self, n=None):
        if not self.rx:
            return None
        if n is None or n >= len(self.rx):
            out = bytes(self.rx)
            self.rx.clear()
            return out
        out = bytes(self.rx[:n])
        del self.rx[:n]
        return out

    def write(self, data):
        if self.responses:
            self.rx.extend(self.responses.pop(0))
        return len(data)


class FakeReader:
    def __init__(self, uids):
        self.uids = list(uids)
        self.firmware = (0x32, 1, 6, 7)

    def init(self):
        return self.firmware

    def read_uid(self):
        return self.uids.pop(0) if self.uids else None


class TestPN532Bundle(unittest.TestCase):
    def test_protocol_and_board_pins(self):
        self.assertEqual(build_frame(b"\x02"), b"\x00\x00\xFF\x02\xFE\xD4\x02\x2A\x00")
        self.assertEqual(default_uart_config("rp2"), (0, 0, 1))
        self.assertEqual(default_uart_config("esp32"), (2, 17, 16))
        p4 = bytes([0x01, 0x01, 0x00, 0x04, 0x08, 0x04, 0xCA, 0xFB, 0xC1, 0x5B])
        self.assertEqual(parse_passive_target(p4), "CA:FB:C1:5B")

    def test_uart_init_and_read(self):
        uart = FakeUART([
            _pn532_reply(0x14),
            _pn532_reply(0x02, bytes([0x32, 0x01, 0x06, 0x07])),
            _pn532_reply(0x32),
            _pn532_reply(0x4A, bytes([0x01, 0x01, 0x00, 0x04, 0x08, 0x04, 0xCA, 0xFB, 0xC1, 0x5B])),
            _pn532_reply(0x4A, bytes([0x00])),
        ])
        pn = PN532UART(uart=uart)
        self.assertEqual(pn.init(), (0x32, 1, 6, 7))
        self.assertEqual(pn.read_uid(), "CA:FB:C1:5B")
        self.assertIsNone(pn.read_uid())

    def test_saved_rfid_cards_json_valid(self):
        cards_file = str(HERE / "rfid_cards.json")
        rfid = BinRFID(reader=FakeReader(["CA:FB:C1:5B", "B4:F5:F3:3C", "3E:29:F4:3C"]), cards_path=cards_file)
        self.assertTrue(rfid.has_all_slots())
        self.assertEqual(rfid.detect()["slot"], "organic")
        self.assertEqual(rfid.detect()["slot"], "plastic")
        self.assertEqual(rfid.detect()["slot"], "metal")

    def test_enroll_rejects_duplicate(self):
        stream = ["11:22:33:44", None, None, "11:22:33:44", None, None, "AA:BB:CC:DD", None, None, "55:66:77:88"]
        with tempfile.TemporaryDirectory() as tmp:
            path = os.path.join(tmp, "rfid_cards.json")
            rfid = BinRFID(reader=FakeReader(stream), cards_path=path)
            learned = rfid.enroll_cards(poll_ms=1)
            self.assertEqual(len(learned), 3)


if __name__ == "__main__":
    unittest.main()
