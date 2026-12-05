import time
import config as cfg

tt_cho = "cho"
tt_napmo = "napmo"
tt_phanloai = "phanloai"
tt_demnguoc = "demnguoc"
tt_napdong = "napdong"


# main
class luongchinh:
    def __init__(self, mh, sv, motor, can, cbpir, cbmpr, cbrfid, cbbnho, cbmqtt, bold):
        self.mh = mh
        self.sv = sv
        self.motor = motor
        self.can = can
        self.pir = cbpir
        self.mpr = cbmpr
        self.rfid = cbrfid
        self.bonho = cbbnho
        self.mqtt = cbmqtt
        self.bold = bold

        self.tt = None
        self.tietkiem = False
        self.moctt = 0
        self.moccho = 0
        self.mochd = 0
        self.hiengt = False
        self.mocgttiep = 0
        self.mocgtdau = 0
        self.mocpl = 0
        self.nhanuv = None
        self.mocuv = 0
        self.phieu = {}
        self.klcuoi = None

        self.vaocho(time.ticks_ms())

    def battietkiem(self, ep=False):
        if self.tietkiem and not ep:
            return
        self.motor.dung()
        self.sv.ngu()
        self.can.ngu()
        self.mpr.ngu()
        self.tietkiem = True

    def tattietkiem(self):
        if not self.tietkiem:
            return
        self.can.thuc()
        self.mpr.thuc()
        self.tietkiem = False

    def vaocho(self, nay, ep=False):
        self.tt = tt_cho
        self.moctt = nay
        self.moccho = nay
        self.hiengt = False
        self.mocgttiep = nay + cfg.cho_gtdau_ms
        self.battietkiem(ep=ep)
        self.mh.hiencho()

    def vaonapmo(self, nay):
        self.tattietkiem()
        self.tt = tt_napmo
        self.moctt = nay
        self.mochd = nay
        if not self.sv.napmo:
            self.sv.monap()
        self.mh.hiennapmo()

    def vaophanloai(self, nay, nhandau):
        self.tattietkiem()
        self.tt = tt_phanloai
        self.moctt = nay
        self.mochd = nay
        self.mocpl = nay
        self.nhanuv = nhandau
        self.mocuv = nay
        self.phieu = {nhandau: 1}
        self.klcuoi = None
        self.klcuoi = self.doccan(mau=3)
        self.mh.hienrac(nhandau, self.klcuoi)

    def doccan(self, mau=3):
        kl = self.can.doc_gam(so_mau=mau)
        if kl is not None:
            return kl
        return self.klcuoi

    def xoayngan(self, loaidich):
        if self.rfid.daudoc.fw is None:
            if self.rfid.daudoc.init() is None:
                return False
        moc = time.ticks_ms()
        dangquay = False
        try:
            while time.ticks_diff(time.ticks_ms(), moc) < cfg.rfid_timeout_ms:
                the = self.rfid.detect()
                if the and the.get("hople") and cfg.maprfid.get(the.get("ngan")) == loaidich:
                    return True
                if not dangquay:
                    self.motor.quay_thuan()
                    dangquay = True
                time.sleep_ms(5)
        finally:
            self.motor.dung()
        return False

    def xarac(self, loai):
        klcuoi = self.doccan(mau=5)
        self.mh.hienrac(loai, klcuoi)
        tong = self.bonho.ghirac(loai, klcuoi)
        self.mqtt.guirac(loai, klcuoi, tong)
        if not self.xoayngan(loai):
            print("timeout rfid:", loai)
        self.sv.dokhay()
        time.sleep_ms(cfg.dokhay_ms)
        self.sv.nangkhay()
        nay = time.ticks_ms()
        self.tt = tt_napmo
        self.moctt = nay
        self.mochd = nay
        self.mh.hiennapmo()

    def chaybuoc(self):
        nay = time.ticks_ms()
        ttmqtt, buoc = self.mqtt.capnhat(lucnay=nay)
        self.mh.capnhatbar(ttmqtt=ttmqtt, buocmqtt=buoc)

        if self.tt == tt_cho:
            if self.pir.detect(luc_nay=nay, xoa_chot=True):
                self.vaonapmo(nay)
                return self.tt
            if time.ticks_diff(nay, self.moccho) >= self.bonho.chukyld_ms:
                self.bold.chay()
                self.vaocho(time.ticks_ms(), ep=True)
                return self.tt
            if not self.hiengt and time.ticks_diff(nay, self.mocgttiep) >= 0:
                self.hiengt = True
                self.mocgtdau = nay
                self.mh.hiengioithieu()
            elif self.hiengt and time.ticks_diff(nay, self.mocgtdau) >= cfg.cho_gthien_ms:
                self.hiengt = False
                self.mocgttiep = nay + cfg.cho_gtlap_ms
                self.mh.hiencho()
            return self.tt

        nhan = self.mpr.phanloai(somau=4, bamtrong=(self.tt != tt_phanloai))["nhan"]
        corac = bool(nhan and nhan != "trong")
        conguoi = self.pir.detect(luc_nay=nay, xoa_chot=True)

        if self.tt == tt_napmo:
            if corac:
                self.vaophanloai(nay, nhan)
            elif conguoi:
                self.mochd = nay
            elif time.ticks_diff(nay, self.mochd) >= cfg.chosaurac_ms:
                self.tt = tt_demnguoc
                self.moctt = nay
                self.mh.hiendemnguoc(cfg.demnguoc_s)
            return self.tt

        if self.tt == tt_phanloai:
            if not corac:
                self.vaonapmo(nay)
                return self.tt
            self.mochd = nay
            self.phieu[nhan] = self.phieu.get(nhan, 0) + 1
            self.klcuoi = self.doccan(mau=3)
            self.mh.hienrac(nhan, self.klcuoi)
            if nhan != self.nhanuv:
                self.nhanuv = nhan
                self.mocuv = nay
            if time.ticks_diff(nay, self.mocuv) >= cfg.mpr_giu_ms:
                self.xarac(self.nhanuv)
            elif time.ticks_diff(nay, self.mocpl) >= cfg.mpr_toida_ms:
                nhanchon = max(self.phieu, key=lambda k: self.phieu[k])
                self.xarac(nhanchon)
            return self.tt

        if self.tt == tt_demnguoc:
            if corac:
                self.vaophanloai(nay, nhan)
            elif conguoi:
                self.vaonapmo(nay)
            else:
                troi = time.ticks_diff(nay, self.moctt)
                tongms = cfg.demnguoc_s * 1000
                if troi >= tongms:
                    self.tt = tt_napdong
                    self.moctt = nay
                    self.pir.xoa()
                    self.mh.hiennapdong()
                else:
                    self.mh.hiendemnguoc((tongms - troi + 999) // 1000)
            return self.tt

        if self.tt == tt_napdong:
            dadong = self.sv.dongnap(kt_huy=lambda: self.pir.detect(luc_nay=time.ticks_ms(), xoa_chot=True))
            if dadong:
                self.vaocho(time.ticks_ms())
            else:
                self.vaonapmo(time.ticks_ms())
            return self.tt

        return self.tt
