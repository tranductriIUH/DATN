import time
import config as cfg


# main
class khoidong:
    def __init__(self, mh, sv, motor, can, cbpir, cbsieuam, cbmpr, cbrfid, cbmqtt):
        self.mh = mh
        self.sv = sv
        self.motor = motor
        self.can = can
        self.pir = cbpir
        self.sieuam = cbsieuam
        self.mpr = cbmpr
        self.rfid = cbrfid
        self.mqtt = cbmqtt

    def dongbogt(self, mocdau):
        nay = time.ticks_ms()
        tt, buoc = self.mqtt.capnhat(lucnay=nay)
        self.mh.capnhatbar(ttmqtt=tt, buocmqtt=buoc)
        if time.ticks_diff(nay, mocdau) < cfg.boot_gt_ms:
            self.mh.hiengioithieu()
        else:
            self.mh.hiencho()

    def chay(self):
        mocdau = time.ticks_ms()
        self.mh.hiengioithieu()
        self.mh.capnhatbar(ttmqtt="disconnected", buocmqtt=0)

        kq = {"servo": self.sv.check()}
        if kq["servo"][0]:
            self.sv.vegoc()

        okcan, tincan = self.can.check()
        if okcan:
            self.can.tru_bi(so_mau=8)
        kq["can"] = (okcan, tincan)

        if self.mpr.sansang:
            self.mpr.thuc()
            self.mpr.trubi(somau=10)
            kq["mpr121"] = (True, "ok")
        else:
            kq["mpr121"] = (False, "chua san sang")

        kq["pir"] = self.pir.check()

        fw = self.rfid.daudoc.init()
        if fw is not None:
            kq["rfid"] = (True, "fw {}.{}".format(fw[1], fw[2]))
        else:
            kq["rfid"] = (False, "khong ket noi")

        dongbo = lambda: self.dongbogt(mocdau)
        dadosa = False
        thedathay = []
        try:
            self.sv.monap(khibuoc=dongbo)
            mocmo = time.ticks_ms()
            self.sv.dokhay(khibuoc=dongbo)
            self.motor.quay_thuan()
            while time.ticks_diff(time.ticks_ms(), mocmo) < cfg.boot_nap_ms:
                self.dongbogt(mocdau)
                if not dadosa:
                    kq["sieuam"] = self.sieuam.check()
                    dadosa = True
                if kq["rfid"][0]:
                    the = self.rfid.detect()
                    if the and the["uid"] not in thedathay:
                        thedathay.append(the["uid"])
                time.sleep_ms(20)
        finally:
            self.motor.dung()
            self.sv.nangkhay(khibuoc=dongbo)
            self.sv.dongnap(khibuoc=dongbo)

        if kq["rfid"][0]:
            kq["rfid"] = (True, "thay={}".format(len(thedathay)))
        if kq["can"][0]:
            self.can.tru_bi(so_mau=5)

        self.mh.hiencho()
        self.mqtt.ketnoi(tgian_ms=cfg.mqtt_nhay_ms, lucnay=time.ticks_ms())
        while self.mqtt.tt == "connecting":
            tt, buoc = self.mqtt.capnhat(lucnay=time.ticks_ms())
            self.mh.capnhatbar(ttmqtt=tt, buocmqtt=buoc)
            time.sleep_ms(80)
        tt, buoc = self.mqtt.capnhat(lucnay=time.ticks_ms())
        self.mh.capnhatbar(ttmqtt=tt, buocmqtt=buoc)
        print("khoidong:", kq)
        return kq
