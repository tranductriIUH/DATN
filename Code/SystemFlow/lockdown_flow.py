import time
import config as cfg


# main
class lockdown:
    def __init__(self, mh, sv, motor, cbrfid, cbsieuam, cbpir, cbbnho, cbmqtt):
        self.mh = mh
        self.sv = sv
        self.motor = motor
        self.rfid = cbrfid
        self.sieuam = cbsieuam
        self.pir = cbpir
        self.bonho = cbbnho
        self.mqtt = cbmqtt

    def capnhatbar(self):
        tt, buoc = self.mqtt.capnhat(lucnay=time.ticks_ms())
        self.mh.capnhatbar(ttmqtt=tt, buocmqtt=buoc)

    def chay(self):
        tong = len(cfg.dsngan)
        daquet = {}
        self.pir.tat()
        self.capnhatbar()
        self.mh.hienquetld(0, tong)
        try:
            self.sv.dokhay()
            moc = time.ticks_ms()
            dangquay = False
            if self.rfid.daudoc.fw is None:
                self.rfid.daudoc.init()
            while (
                self.rfid.daudoc.fw is not None
                and len(daquet) < tong
                and time.ticks_diff(time.ticks_ms(), moc) < cfg.ld_timeout_ms
            ):
                the = self.rfid.detect()
                if the and the.get("hople"):
                    loai = cfg.maprfid.get(the.get("ngan"))
                    if loai in cfg.dsngan and loai not in daquet:
                        self.motor.dung()
                        dangquay = False
                        time.sleep_ms(200)
                        mucday, _ = self.sieuam.doc_muc_day(so_mau=5)
                        daquet[loai] = mucday
                        self.capnhatbar()
                        self.mh.hienquetld(len(daquet), tong)
                        if len(daquet) < tong:
                            self.motor.quay_thuan()
                            dangquay = True
                        continue
                if not dangquay and len(daquet) < tong:
                    self.motor.quay_thuan()
                    dangquay = True
                self.capnhatbar()
                time.sleep_ms(5)

            self.motor.dung()
            thongke, tiep_ms, giong, dsreset = self.bonho.chotld(daquet)
            self.mqtt.guilockdown(thongke)
            self.capnhatbar()
            self.mh.hien3ngan(thongke)
            mochien = time.ticks_ms()
            while time.ticks_diff(time.ticks_ms(), mochien) < cfg.ld_hien_ms:
                self.capnhatbar()
                time.sleep_ms(100)
            print("lockdown:", thongke, "giong:", giong, "tiep_s:", tiep_ms // 1000, "reset:", dsreset)
            return thongke, tiep_ms
        finally:
            self.motor.dung()
            self.sv.nangkhay()
            self.pir.bat()
