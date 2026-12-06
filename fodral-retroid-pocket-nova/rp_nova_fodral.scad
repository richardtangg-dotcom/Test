// ============================================================================
//  Fodral / bumper för Retroid Pocket Nova (standardskal med platt baksida)
//  Utskrift: Bambu Lab P2S, baksidan mot byggplattan, inga supports.
//
//  Alla mått i mm. Kontrollmät din enhet med skjutmått och justera
//  parametrarna nedan innan du skriver ut hela fodralet. Skriv gärna ut
//  part = "fit" först (en tunn ram, ca 10–15 min) för att testa passformen.
// ============================================================================

/* [Vad ska renderas] */
part = "case";            // ["case", "fit"]  case = helt fodral, fit = passformsram

/* [Material] */
material = "TPU";         // ["TPU", "PETG", "PLA"]

/* [Enhetens mått – MÄT DIN ENHET] */
dev_w   = 169.9;          // bredd (vänster–höger)
dev_h   = 84.1;           // höjd (botten–topp)
dev_t   = 15.6;           // tjocklek, platt baksida
dev_r   = 10.0;           // hörnradie sett framifrån
edge_r  = 3.0;            // ungefärlig rundning på framkantens kant

/* [Fodralets godstjocklek] */
back_t  = 1.6;            // baksidans tjocklek
wall    = 1.8;            // sidoväggarnas tjocklek
lip_t   = 1.2;            // framkantens läpp, tjocklek
lip_tpu = 1.8;            // hur långt läppen griper in över fronten (TPU)
lip_hard= 1.0;            // samma för PETG/PLA (styvare material = mindre grepp)

/* [Toppkant – axelknappar, M1/M2, power, volym] */
top_cut_drop = 20;        // hur långt ner på sidorna toppen är öppen (axelknappar i hörnen)
top_lip_h    = 2.0;       // låg kant längs toppen mot baksidan som hindrar enheten att glida ut (0 = av)
top_lip_len  = 90;        // längd på den låga kanten, centrerad (håller fri från L2/R2 i hörnen)

/* [Underkant – USB-C, 3,5 mm, microSD] */
bot_cut_w    = 110;       // bredd på öppningen i underkanten
bot_cut_x    = 0;         // förskjutning av öppningen (+ = åt höger sett framifrån)
bot_band     = 3.0;       // kvarvarande band mot baksidan under öppningen

/* [Baksida – ventilation] */
back_vent      = true;    // hexagonmönster i baksidan (luft till fläkten, mindre material)
vent_w         = 120;
vent_h         = 46;
vent_y         = 4;       // förskjutning uppåt (+) från mitten
hex_d          = 7;       // hexagonens storlek (spets till spets)
hex_web        = 1.8;     // materialet mellan hålen

/* [Extra urtag] */
// Lista med extra urtag om du hittar knappar/portar som behöver plats:
// [kant, centrum_längs_kanten, bredd, z_från_baksida, z_till]
// kant: "left", "right", "bottom", "top". Centrum mäts från kantens mitt,
// + = åt höger (botten/topp) resp. uppåt (vänster/höger), sett framifrån.
// Z mäts från enhetens baksida (0) mot fronten (dev_t).
extra_cuts = [
  // ["right", 10, 15, 4, 12],
];

/* [Hidden] */
$fn = 64;
eps = 0.01;

is_tpu = material == "TPU";
clr    = is_tpu ? 0.15 : 0.30;           // spel runt enheten
lip_w  = is_tpu ? lip_tpu : lip_hard;

// Kavitetens (enhetens + spel) mått
cw = dev_w + 2*clr;
ch = dev_h + 2*clr;
cr = dev_r + clr;
// Yttermått
ow = cw + 2*wall;
oh = ch + 2*wall;
orr = cr + wall;

z_dev0 = back_t;                          // enhetens baksida
z_front = back_t + dev_t + clr;           // enhetens framsida
H = z_front + lip_t;                      // fodralets totala höjd

module rrect(w, h, r) {
  r2 = min(r, w/2 - eps, h/2 - eps);
  offset(r = r2) square([w - 2*r2, h - 2*r2], center = true);
}

module slab(w, h, r, z, t = eps) {
  translate([0, 0, z]) linear_extrude(t) rrect(w, h, r);
}

// Yttre skal med avfasade kanter (fram och bak)
module outer_body() {
  ch_b = 0.8;   // fas mot byggplattan (minskar elefantfot)
  ch_f = 1.0;   // fas/rundning mot fronten
  hull() {
    slab(ow - 2*ch_b, oh - 2*ch_b, orr - ch_b, 0);
    slab(ow, oh, orr, ch_b);
    slab(ow, oh, orr, H - ch_f - eps);
    slab(ow - 2*ch_f, oh - 2*ch_f, orr - ch_f, H - eps);
  }
}

// Kaviteten: rak upp, sedan 45° fas in till läppöppningen (inga supports behövs)
module cavity() {
  z_chamfer = z_front - lip_w;
  hull() {
    slab(cw, ch, cr, z_dev0);
    slab(cw, ch, cr, z_chamfer);
    slab(cw - 2*lip_w, ch - 2*lip_w, max(cr - lip_w, 1), z_front);
  }
  // läppöppningen genom fronten
  translate([0, 0, z_front - eps])
    linear_extrude(lip_t + 1) rrect(cw - 2*lip_w, ch - 2*lip_w, max(cr - lip_w, 1));
}

// Öppen topp: axelknappar, M1/M2, power, volym, ev. fläktutblås
module top_cut() {
  y0 = ch/2 - top_cut_drop;
  zc = z_dev0 + top_lip_h;
  translate([-ow/2 - 1, y0, zc]) cube([ow + 2, oh, H]);
  // Ta bort den låga kanten utanför top_lip_len (fri från L2/R2 i hörnen)
  if (top_lip_h > 0) {
    for (s = [-1, 1])
      translate([s > 0 ? top_lip_len/2 : -ow/2 - 1, y0, z_dev0 - eps])
        cube([ow/2 + 1 - top_lip_len/2, oh, top_lip_h + 2*eps]);
  }
}

// Öppning i underkanten för portar och microSD, öppen mot fronten
module bottom_cut() {
  z0 = z_dev0 + bot_band;
  rr = 2.5;
  translate([bot_cut_x, -ch/2 + lip_w + 1, 0])
    rotate([90, 0, 0])
      linear_extrude(wall + lip_w + 5)
        hull() {
          for (s = [-1, 1]) translate([s * (bot_cut_w/2 - rr), z0 + rr]) circle(r = rr);
          translate([-bot_cut_w/2, H]) square([bot_cut_w, 1]);
        }
}

// Generiska urtag
module extra_cut(c) {
  edge = c[0]; pos = c[1]; w = c[2]; za = z_dev0 + c[3]; zb = z_dev0 + c[4];
  rr = min(2, (zb - za)/2, w/2);
  module prof() hull() for (x = [-w/2 + rr, w/2 - rr], z = [za + rr, zb - rr])
    translate([x, z]) circle(r = rr);
  if (edge == "bottom")
    translate([pos, -ch/2 + lip_w + 1, 0]) rotate([90, 0, 0]) linear_extrude(wall + lip_w + 5) prof();
  else if (edge == "top")
    translate([pos, ch/2 - lip_w - 1, 0]) rotate([-90, 0, 0]) mirror([0, 1, 0]) linear_extrude(wall + lip_w + 5) prof();
  else if (edge == "left")
    translate([-cw/2 + lip_w + 1, pos, 0]) rotate([90, 0, -90]) linear_extrude(wall + lip_w + 5) prof();
  else if (edge == "right")
    translate([cw/2 - lip_w - 1, pos, 0]) rotate([90, 0, 90]) mirror([1, 0, 0]) linear_extrude(wall + lip_w + 5) prof();
}

module hex_grid() {
  dx = hex_d * sqrt(3)/2 + hex_web;      // avstånd mellan hålcentrum i x
  dy = dx * sqrt(3)/2;
  nx = ceil(vent_w / dx) + 2;
  ny = ceil(vent_h / dy) + 2;
  // bara hela hexagoner inom området (inga tunna flisor i kanten)
  for (j = [-ny:ny], i = [-nx:nx]) {
    x = i*dx + (abs(j) % 2) * dx/2;
    y = j*dy;
    if (abs(x) + hex_d/2 <= vent_w/2 && abs(y) + hex_d/2 <= vent_h/2)
      translate([x, vent_y + y]) rotate(30) circle(d = hex_d, $fn = 6);
  }
}

module case_body() {
  difference() {
    outer_body();
    cavity();
    top_cut();
    bottom_cut();
    for (c = extra_cuts) extra_cut(c);
    if (back_vent)
      translate([0, 0, -1]) linear_extrude(back_t + 2) hex_grid();
  }
}

module fit_ring() {
  // Översta delen av fodralet (läpp + 4 mm vägg), flyttad ner till plattan
  ring_h = lip_t + lip_w + 4;
  translate([0, 0, -(H - ring_h)])
    intersection() {
      case_body();
      translate([-ow, -oh, H - ring_h]) cube([2*ow, 2*oh, ring_h + 1]);
    }
}

if (part == "fit") fit_ring();
else case_body();

echo(str("Yttermått: ", ow, " x ", oh, " x ", H, " mm  (", material, ", spel ", clr, " mm, läpp ", lip_w, " mm)"));
