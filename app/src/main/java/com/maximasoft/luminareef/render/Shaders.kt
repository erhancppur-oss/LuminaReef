package com.maximasoft.luminareef.render

/**
 * All GLSL (ES 1.00) used by the aquarium. Everything visual is procedural:
 * water, rays, caustics, substrates, rain on the glass. No image assets.
 */
object Shaders {

    private const val PRECISION = """
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
"""

    private const val NOISE = """
float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}
vec2 hash2(vec2 p) { return vec2(hash(p), hash(p + 17.17)); }
float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x),
               mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}
float fbm(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) { v += a * noise(p); p *= 2.03; a *= 0.5; }
    return v;
}
// x = nearest, y = second nearest, z = cell id
vec3 voronoi(vec2 p, float t, float anim) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    float f1 = 8.0;
    float f2 = 8.0;
    float id = 0.0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 g = vec2(float(x), float(y));
            vec2 o = hash2(i + g);
            o = mix(o, 0.5 + 0.42 * sin(t + 6.2831 * o), anim);
            float d = length(g + o - f);
            if (d < f1) { f2 = f1; f1 = d; id = hash(i + g + 3.1); }
            else if (d < f2) { f2 = d; }
        }
    }
    return vec3(f1, f2, id);
}
// Cheap dancing-light pattern (thin bright lines where three waves cancel out).
float caus2(vec2 p, float t) {
    vec2 q = p * 7.0;
    float a = sin(q.x + sin(q.y * 0.8 + t) + t * 0.6);
    float b = sin(q.y * 1.1 + sin(q.x * 0.9 - t * 0.8) - t * 0.5);
    float c = sin((q.x + q.y) * 0.7 + sin(q.x * 0.5 + t * 0.7));
    float v = (a + b + c) / 3.0;
    return pow(1.0 - abs(v), 7.0);
}
"""

    const val FULLSCREEN_VS = """
attribute vec2 aPos;
varying vec2 vUv;
void main() {
    vUv = vec2(aPos.x * 0.5 + 0.5, 0.5 - aPos.y * 0.5);
    gl_Position = vec4(aPos, 0.0, 1.0);
}
"""

    val BACKGROUND_FS = PRECISION + NOISE + """
varying vec2 vUv;
uniform float uTime;
uniform float uAspect;
uniform vec3 uTop;
uniform vec3 uDeep;
uniform vec3 uAmbient;
uniform float uLight;
uniform float uSunset;
uniform float uNight;
uniform float uRays;
uniform float uFlash;
uniform vec3 uSubBase;
uniform vec3 uSubAccent;
uniform float uSubPattern;
uniform vec2 uPar;
uniform vec4 uRipples[6];

const float SURF = 0.045;
const float FLOOR_Y = 0.845;

vec3 substrate(vec2 sp, float v) {
    vec3 b = uSubBase;
    vec3 a = uSubAccent;
    float n = fbm(sp * 3.0);
    vec3 c;
    if (uSubPattern < 0.5) {
        float r = sin(sp.y * 14.0 + fbm(sp * 1.5) * 5.0);
        c = mix(b, a, 0.35 + 0.22 * r + 0.35 * (n - 0.5));
        c += (hash(floor(sp * 160.0)) - 0.5) * 0.07;
    } else if (uSubPattern < 1.5) {
        vec3 vo = voronoi(sp * 7.0, 0.0, 0.0);
        float stone = smoothstep(0.0, 0.22, vo.y - vo.x);
        c = mix(b, a, vo.z) * (0.72 + 0.4 * smoothstep(0.65, 0.0, vo.x));
        c *= 0.9 + 0.2 * hash(vec2(vo.z, 3.0));
        c = mix(c * 0.3, c, stone);
    } else if (uSubPattern < 2.5) {
        c = mix(b, a, n * 0.7);
        float s = hash(floor(sp * 90.0));
        c += step(0.982, s) * (0.5 + 0.5 * sin(uTime * 3.0 + s * 80.0)) * vec3(0.9, 0.92, 1.0) * 0.8;
    } else if (uSubPattern < 3.5) {
        vec3 vo = voronoi(sp * 4.5, 0.0, 0.0);
        vec3 pal = 0.62 + 0.38 * cos(6.2831 * (vo.z + vec3(0.0, 0.33, 0.67)));
        pal = mix(pal, b, 0.3);
        float stone = smoothstep(0.0, 0.28, vo.y - vo.x);
        c = pal * (0.68 + 0.5 * smoothstep(0.7, 0.0, vo.x));
        c = mix(a * 0.25, c, stone);
    } else {
        c = mix(b, a, 0.3 + 0.45 * (n - 0.5)) + (hash(floor(sp * 150.0)) - 0.5) * 0.06;
        vec3 vo = voronoi(sp * 9.0, 0.0, 0.0);
        c = mix(c, vec3(1.0, 0.97, 0.95), smoothstep(0.14, 0.06, vo.x) * step(0.72, vo.z));
    }
    return c;
}

void main() {
    vec2 uv = vUv;
    float t = uTime;
    vec2 p = vec2(uv.x * uAspect, uv.y);
    float depth = clamp((uv.y - SURF) / (1.0 - SURF), 0.0, 1.0);

    vec3 col = mix(uTop, uDeep, pow(depth, 0.85));
    col *= 0.86 + 0.24 * (1.0 - abs(uv.x - 0.5) * 1.4) * (1.0 - depth * 0.5);
    col = mix(col, col * vec3(1.35, 0.85, 0.65) + vec3(0.10, 0.03, 0.0), uSunset * (1.0 - depth) * 0.85);

    vec3 rayCol = mix(vec3(1.0, 0.97, 0.86), vec3(1.0, 0.72, 0.45), uSunset);
    rayCol = mix(rayCol, vec3(0.45, 0.62, 1.0), uNight);

    // far ridges and silhouettes (parallax with tilt)
    vec3 fogc = mix(uDeep, uTop, 0.35);
    float px1 = p.x + uPar.x * 0.015;
    float r1 = 0.58 + 0.11 * fbm(vec2(px1 * 1.3, 1.7));
    float far1 = smoothstep(r1, r1 + 0.012, uv.y);
    col = mix(col, mix(col, fogc * 0.78, 0.5), far1);
    float kx = px1 * 4.0 + sin(uv.y * 7.0 + t * 0.6 + floor(px1 * 4.0)) * 0.12;
    float kh = hash(vec2(floor(kx), 2.0));
    float strand = smoothstep(0.09, 0.0, abs(fract(kx) - 0.5)) * step(0.55, kh) * smoothstep(0.3 + kh * 0.2, 0.7, uv.y);
    col = mix(col, col * 0.78, strand * 0.55);
    float px2 = p.x + uPar.x * 0.03;
    float r2 = 0.69 + 0.1 * fbm(vec2(px2 * 2.1 + 5.0, 3.3));
    float far2 = smoothstep(r2, r2 + 0.008, uv.y);
    col = mix(col, col * 0.7 + uDeep * 0.12, far2 * 0.8);

    // god rays
    float rx = p.x + uv.y * 0.45 + uPar.x * 0.01;
    float ray = smoothstep(0.55, 1.0, sin(rx * 6.0 + t * 0.25) * 0.5 + 0.5);
    ray += smoothstep(0.65, 1.0, sin(rx * 11.0 - t * 0.35 + 1.3) * 0.5 + 0.5) * 0.7;
    ray += smoothstep(0.75, 1.0, sin(rx * 3.0 + t * 0.15 + 2.1) * 0.5 + 0.5) * 0.8;
    ray *= 0.5 + 0.5 * noise(vec2(rx * 3.0, t * 0.2));
    ray *= pow(1.0 - depth, 1.5) * uRays;
    col += rayCol * ray * 0.22 * (uLight * 0.85 + 0.15);
    col += rayCol * caus2(p * 0.6 + vec2(0.0, t * 0.02), t * 0.8) * 0.045 * uLight * (1.0 - depth);

    // floor
    float fy = FLOOR_Y + 0.012 * sin(p.x * 3.3) + 0.02 * fbm(vec2(p.x * 2.0, 9.0));
    if (uv.y > fy - 0.02) {
        float v = clamp((uv.y - fy) / (1.0 - fy), 0.0, 1.0);
        float fz = 1.0 / (0.3 + v * 1.2);
        vec2 sp = vec2((p.x - uAspect * 0.5 + uPar.x * 0.01) * fz, fz * 1.6);
        vec3 sub = substrate(sp, v);
        vec3 c1 = voronoi(sp * 2.2 + vec2(t * 0.03, 0.0), t * 0.7, 1.0);
        vec3 c2 = voronoi(sp * 3.6 + vec2(3.1, 1.7), t * 0.9, 1.0);
        float ca = (1.0 - smoothstep(0.0, 0.13, c1.y - c1.x)) * 0.7 + (1.0 - smoothstep(0.0, 0.09, c2.y - c2.x)) * 0.45;
        sub += rayCol * ca * 0.32 * uLight;
        sub *= mix(0.5, 1.05, v);
        float edge = smoothstep(fy - 0.02, fy + 0.01, uv.y);
        col = mix(col, sub, edge);
    }

    // water surface seen from below
    float wave = 0.004 * sin(p.x * 18.0 + t * 1.6) + 0.003 * sin(p.x * 31.0 - t * 2.1);
    for (int i = 0; i < 6; i++) {
        vec4 r = uRipples[i];
        float dx = abs(p.x - r.x);
        wave += r.z * 0.007 * sin(dx * 70.0 - r.y * 12.0) * exp(-dx * 9.0) * exp(-r.y * 1.4);
    }
    float sd = uv.y - (SURF + wave);
    float shimmer = exp(-max(sd, 0.0) * 55.0) * (0.6 + 0.4 * sin(p.x * 40.0 + t * 3.0 + sin(p.x * 7.0)));
    col += rayCol * shimmer * 0.22 * (0.4 + 0.6 * uLight);
    if (sd < 0.0) {
        // looking up through the glass lid: a soft light strip
        vec3 air = mix(vec3(0.86, 0.94, 0.97), vec3(0.08, 0.09, 0.2), uNight);
        air = mix(air, vec3(1.0, 0.82, 0.66), uSunset * 0.5);
        air *= 0.75 + 0.25 * smoothstep(0.0, SURF, uv.y);
        col = mix(air / max(uAmbient, vec3(0.2)), col, smoothstep(-0.006, 0.0, sd));
    }
    col += rayCol * smoothstep(0.004, 0.0, abs(sd)) * 0.35;
    // total internal reflection: just under the surface the water mirrors the tank, a darker shimmering band
    float tir = smoothstep(0.0, 0.012, sd) * smoothstep(0.07, 0.02, sd);
    float mirror = 0.5 + 0.5 * sin(p.x * 26.0 + t * 1.3 + sin(p.x * 9.0 - t * 0.7) * 2.0);
    col = mix(col, col * (0.82 + 0.3 * mirror) + uDeep * 0.08, tir * 0.55 * (0.5 + 0.5 * uLight));

    col *= uAmbient;
    col += uFlash * vec3(0.6, 0.7, 0.9) * (1.0 - depth * 0.5);
    gl_FragColor = vec4(col, 1.0);
}
"""

    const val SPRITE_VS = """
attribute vec2 aUv;
uniform vec2 uWorld;
uniform vec2 uCenter;
uniform vec2 uSize;
uniform float uAngle;
uniform float uMode;
uniform float uPhase;
uniform float uAmp;
uniform float uTime;
uniform float uTailBase;
varying vec2 vUv;
varying vec2 vWorld;
void main() {
    vec2 uv = aUv;
    vec2 l = uv - 0.5;
    if (uMode > 0.5 && uMode < 1.5) {
        // fish seen from the side: the tail foreshortens as it sweeps, fins flex
        float tb = uTailBase;
        if (uv.x < tb) {
            float k = (tb - uv.x) / tb;
            l.x = (tb - 0.5) - (tb - uv.x) * (0.74 + 0.26 * cos(uPhase));
            l.y += sin(uPhase - k * 1.6) * k * k * uAmp * 0.55;
        }
        l.y += sin(uPhase - uv.x * 3.0) * uAmp * 0.1 * (1.0 - uv.x);
    } else if (uMode > 1.5 && uMode < 2.5) {
        float h = 1.0 - uv.y;
        l.x += uAmp * h * h * sin(uTime * 1.1 + uPhase + h * 2.5) + uAmp * 0.3 * h * sin(uTime * 2.3 + uPhase * 1.7 + h * 5.0);
    } else if (uMode > 2.5 && uMode < 3.5) {
        float bell = smoothstep(0.42, 0.0, uv.y);
        float pulse = sin(uPhase);
        l.x *= 1.0 + 0.13 * pulse * bell - 0.04 * pulse * (1.0 - bell);
        l.y *= 1.0 - 0.06 * pulse * bell;
        l.x += (1.0 - bell) * sin(uv.y * 9.0 - uTime * 2.0 + uPhase * 0.3) * 0.05 * uv.y;
    } else if (uMode > 3.5) {
        float h = uv.y;
        l.x += uAmp * h * h * sin(uTime * 0.9 + uPhase);
        l.y += uAmp * 0.2 * sin(uTime * 0.7 + uPhase + uv.x * 3.0);
    }
    vec2 s = l * uSize;
    float c = cos(uAngle);
    float sn = sin(uAngle);
    s = vec2(s.x * c - s.y * sn, s.x * sn + s.y * c);
    vec2 w = uCenter + s;
    vWorld = w;
    vUv = uv;
    gl_Position = vec4(w.x / uWorld.x * 2.0 - 1.0, 1.0 - w.y * 2.0, 0.0, 1.0);
}
"""

    val SPRITE_FS = PRECISION + NOISE + """
varying vec2 vUv;
varying vec2 vWorld;
uniform sampler2D uTex;
uniform vec3 uAmbient;
uniform float uFog;
uniform vec3 uFogColor;
uniform vec3 uGlow;
uniform float uGlowAmt;
uniform float uCaus;
uniform float uTime;
uniform float uAlpha;
uniform float uHighlight;
uniform float uFlash;
uniform float uAbsorb;
void main() {
    vec4 tex = texture2D(uTex, vUv);
    if (tex.a < 0.004) discard;
    vec3 c = tex.rgb * uAmbient;
    // water swallows red light first: deeper things look cooler and bluer
    float dep = clamp((vWorld.y - 0.05) / 0.9, 0.0, 1.0);
    c *= mix(vec3(1.0), vec3(0.74, 0.92, 1.02), dep * uAbsorb);
    // soft top light: backs catch the sun, bellies fall into shade
    c *= 1.0 + 0.12 * uAbsorb * (0.45 - vUv.y);
    float ca = caus2(vWorld, uTime * 0.8);
    c += tex.rgb * ca * uCaus * (1.1 - vUv.y * 0.6);
    c *= 1.0 + 0.18 * uCaus * (0.5 - vUv.y);
    c = mix(c, uFogColor * tex.a, uFog);
    float lum = dot(tex.rgb, vec3(0.3, 0.5, 0.2));
    c += uGlow * uGlowAmt * (0.25 * tex.a + 0.9 * lum);
    c += uHighlight * vec3(0.25, 0.55, 0.65) * tex.a * (0.65 + 0.35 * sin(uTime * 6.0));
    c += uFlash * tex.rgb * 0.6;
    gl_FragColor = vec4(c, tex.a) * uAlpha;
}
"""

    const val HALO_VS = """
attribute vec2 aUv;
uniform vec2 uWorld;
uniform vec2 uCenter;
uniform vec2 uSize;
varying vec2 vP;
void main() {
    vP = aUv * 2.0 - 1.0;
    vec2 w = uCenter + vP * uSize * 0.5;
    gl_Position = vec4(w.x / uWorld.x * 2.0 - 1.0, 1.0 - w.y * 2.0, 0.0, 1.0);
}
"""

    val HALO_FS = PRECISION + """
varying vec2 vP;
uniform vec3 uColor;
uniform float uAlpha;
void main() {
    float d = length(vP);
    float a = exp(-d * d * 5.5) * smoothstep(1.0, 0.5, d);
    gl_FragColor = vec4(uColor * a * uAlpha, 0.0);
}
"""

    const val PARTICLE_VS = """
attribute vec4 aP;
attribute vec4 aC;
uniform vec2 uWorld;
varying vec4 vC;
varying float vA;
void main() {
    vC = aC;
    vA = aP.w;
    gl_PointSize = aP.z;
    gl_Position = vec4(aP.x / uWorld.x * 2.0 - 1.0, 1.0 - aP.y * 2.0, 0.0, 1.0);
}
"""

    val PARTICLE_FS = PRECISION + """
varying vec4 vC;
varying float vA;
void main() {
    vec2 q = gl_PointCoord * 2.0 - 1.0;
    float d = length(q);
    if (d > 1.0) discard;
    float kind = vC.a;
    vec3 col;
    float a;
    if (kind < 0.5) {
        a = exp(-d * d * 4.0);
        col = vC.rgb * a;
        a *= 0.35;
    } else if (kind < 1.5) {
        float ring = smoothstep(0.72, 0.93, d) * smoothstep(1.0, 0.93, d);
        float hl = smoothstep(0.38, 0.0, length(q - vec2(-0.38, -0.38)));
        float body = 0.07;
        a = ring * 0.75 + hl * 0.9 + body;
        col = vC.rgb * a;
    } else if (kind < 2.5) {
        a = smoothstep(1.0, 0.78, d);
        float shade = 0.65 + 0.35 * (0.5 - q.y * 0.5) - d * 0.25;
        col = vC.rgb * shade * a;
    } else {
        a = smoothstep(1.0, 0.0, d);
        col = vC.rgb * a;
    }
    gl_FragColor = vec4(col, a) * vA;
}
"""

    val COMPOSITE_FS = PRECISION + NOISE + """
varying vec2 vUv;
uniform sampler2D uScene;
uniform float uTime;
uniform float uAspect;
uniform float uRain;
uniform float uVignette;
uniform float uFlash;
uniform float uSunset;
uniform float uDim;

vec3 rainLayer(vec2 uv, float t) {
    vec2 asp = vec2(uAspect, 1.0);
    vec3 o = vec3(0.0);
    // beads that appear and slowly evaporate
    vec2 g = uv * asp * 13.0;
    vec2 id = floor(g);
    vec2 f = fract(g) - 0.5;
    float h = hash(id);
    vec2 c = (vec2(hash(id + 3.1), hash(id + 7.7)) - 0.5) * 0.7;
    float life = fract(t * 0.07 + h * 13.0);
    float r = (0.1 + 0.2 * hash(id + 1.9)) * smoothstep(0.0, 0.08, life) * smoothstep(1.0, 0.5, life);
    vec2 d = f - c;
    float m = smoothstep(r, r * 0.45, length(d)) * step(0.4, h);
    o.xy += d * m * 0.09;
    o.z += m;
    // small mist beads
    vec2 g3 = uv * asp * 40.0;
    vec2 id3 = floor(g3);
    vec2 f3 = fract(g3) - 0.5 - (hash2(id3) - 0.5) * 0.6;
    float m3 = smoothstep(0.16, 0.06, length(f3)) * step(0.7, hash(id3 + 5.0));
    o.xy += f3 * m3 * 0.02;
    o.z += m3 * 0.4;
    // drops sliding down the glass, leaving a trail
    float cols = 6.0;
    float gx = uv.x * uAspect * cols;
    float col = floor(gx);
    float hc = hash(vec2(col, 7.0));
    if (hc > 0.35) {
        float speed = 0.12 + 0.22 * hc;
        float yPos = fract(t * speed + hc * 5.0) * 1.3 - 0.15;
        float cx = (col + 0.5 + sin(uv.y * 23.0 + hc * 10.0) * 0.12) / (uAspect * cols);
        vec2 dv = vec2((uv.x - cx) * uAspect, (uv.y - yPos) * 0.75);
        float rr = 0.012 + 0.008 * hc;
        float md = smoothstep(rr, rr * 0.35, length(dv));
        o.xy += dv * md * 1.6;
        o.z += md;
        float trail = smoothstep(0.0035, 0.0, abs(dv.x)) * step(uv.y, yPos) * smoothstep(-0.35, 0.0, uv.y - yPos);
        float bead = step(0.55, fract(uv.y * 60.0 + hc * 3.0));
        o.z += trail * 0.18 * bead;
        o.xy += vec2(dv.x, 0.0) * trail * bead * 0.6;
    }
    return o;
}

void main() {
    vec2 uv = vUv;
    vec3 r = vec3(0.0);
    if (uRain > 0.01) r = rainLayer(uv, uTime) * uRain;
    vec2 tuv = vec2(uv.x, 1.0 - uv.y) + vec2(r.x, -r.y);
    vec3 c = texture2D(uScene, tuv).rgb;
    c += r.z * 0.05;
    c = mix(c, c * 0.86 + vec3(0.02, 0.03, 0.04), uRain * 0.25);
    vec2 q = uv - 0.5;
    q.y *= 0.85;
    c *= 1.0 - dot(q, q) * uVignette;
    c = mix(c, c * vec3(1.05, 0.95, 0.9), uSunset * 0.25);
    c += uFlash * 0.22;
    c *= uDim;
    c += (hash(uv * vec2(1234.0, 987.0) + fract(uTime)) - 0.5) / 255.0;
    gl_FragColor = vec4(c, 1.0);
}
"""
}
