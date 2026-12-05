# main
dsngan = ("huu_co", "vo_co", "kim_loai")
maprfid = {"organic": "huu_co", "plastic": "vo_co", "metal": "kim_loai"}

i2c0_sda, i2c0_scl, i2c0_freq = 8, 9, 100_000
mpr_addr, mpr_irq = 0x5A, 10

i2c1_sda, i2c1_scl, i2c1_freq = 6, 7, 100_000
pca_addr = 0x40

rfid_uart, rfid_tx, rfid_rx, rfid_baud = 0, 0, 1, 115_200
hx_dout, hx_sck, hx_calib = 26, 27, "hx711_calib.json"
pir_chan, pir_tgian = 11, 150

us_trig, us_echo = 2, 3
thung_cm = 30.0
kcrong_cm = 45.0

dc_rpwm, dc_lpwm, dc_freq = 12, 13, 10_000
dc_tocdo = 25
dc_thuanrpwm = True

pin_adc = 28
pin_r26, pin_r27 = 120_000.0, 27_000.0

j1_kenh, j1_dong, j1_mo = 13, 1944, 500
j2_kenh, j2_ngang, j2_do = 14, 1611, 500
batj3, j3_kenh, j3_khoa, j3_mo = False, 15, 1000, 500
sv_buoc, sv_tre = 11, 25

boot_nap_ms = 12_000
boot_gt_ms = 5_000
mqtt_nhay_ms = 2_500

cho_gtdau_ms = 10_000
cho_gtlap_ms = 15_000
cho_gthien_ms = 5_000

mpr_giu_ms = 2_000
mpr_toida_ms = 5_000
rfid_timeout_ms = 15_000
dokhay_ms = 1_800
chosaurac_ms = 3_000
demnguoc_s = 6

ld_thuong_ms = 90_000
ld_dai_ms = 600_000
ld_timeout_ms = 20_000
ld_hien_ms = 4_000
ld_saisopt = 3.0
ld_saisog = 5.0
resettu_pt = 5.0
resetve_pt = 2.0

treloop_ms = 60
