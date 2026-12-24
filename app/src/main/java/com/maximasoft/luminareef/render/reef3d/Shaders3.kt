package com.maximasoft.luminareef.render.reef3d

/** GLSL ES 3.00 for the 3D reef. World units: the tank is ~1 high; the camera sits at the origin looking down -Z. */
object Shaders3 {
    /** World size of one tile of the wave / caustic textures. */
    const val TILE = 1.2f
    const val SURF_Y = 0.455f

    private const val HEAD = "#version 300 es\nprecision highp float;\nprecision highp int;\nprecision highp sampler2DShadow;\n"

    private const val NOISE = """
float hash(vec2 p){ p=fract(p*vec2(123.34,456.21)); p+=dot(p,p+45.32); return fract(p.x*p.y); }
vec2 hash2(vec2 p){ return vec2(hash(p),hash(p+17.17)); }
float noise(vec2 p){ vec2 i=floor(p),f=fract(p); vec2 u=f*f*(3.0-2.0*f);
 return mix(mix(hash(i),hash(i+vec2(1,0)),u.x),mix(hash(i+vec2(0,1)),hash(i+vec2(1,1)),u.x),u.y); }
float fbm(vec2 p){ float v=0.0,a=0.5; for(int i=0;i<5;i++){ v+=a*noise(p); p*=2.03; a*=0.5; } return v; }
// tiling versions: P = period in cells
float thash(vec2 i,float P){ return hash(mod(i,P)); }
float tnoise(vec2 p,float P){ vec2 i=floor(p),f=fract(p); vec2 u=f*f*(3.0-2.0*f);
 return mix(mix(thash(i,P),thash(i+vec2(1,0),P),u.x),mix(thash(i+vec2(0,1),P),thash(i+vec2(1,1),P),u.x),u.y); }
float tfbm(vec2 p,float P){ float v=0.0,a=0.5; for(int i=0;i<6;i++){ v+=a*tnoise(p,P); p*=2.0; P*=2.0; a*=0.5; } return v; }
// x nearest, y second, z id
vec3 tvor(vec2 p,float P,float jit){ vec2 i=floor(p),f=fract(p); float f1=8.0,f2=8.0,id=0.0;
 for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){ vec2 g=vec2(x,y); vec2 c=mod(i+g,P); vec2 o=0.5+(hash2(c)-0.5)*jit; float d=length(g+o-f);
  if(d<f1){f2=f1;f1=d;id=hash(c+3.1);} else if(d<f2) f2=d; } return vec3(f1,f2,id); }
"""

    const val FULL_VS = "#version 300 es\nlayout(location=0) in vec2 aPos; out vec2 vUv; void main(){ vUv=aPos*0.5+0.5; gl_Position=vec4(aPos,0.0,1.0); }"

    // ------------------------------------------------------------------ waves & caustics

    /** 16 directional waves with whole-number wave vectors, so the field tiles perfectly. */
    private val WAVES = buildString {
        val r = java.util.Random(11)
        append("const vec4 W[16]=vec4[16](")
        val dirs = intArrayOf(1, 2, -2, 1, 3, 1, -1, 3, 3, -3, 4, 2, 2, 5, -5, 2, 5, 4, -4, 6, 7, 1, 1, 8, 8, -5, -7, 7, 11, 3, 4, -12)
        for (i in 0 until 16) {
            val kx = dirs[i * 2]; val kz = dirs[i * 2 + 1]
            val k = kotlin.math.sqrt((kx * kx + kz * kz).toFloat())
            val amp = 0.0125f / Math.pow(k.toDouble(), 1.42).toFloat()
            if (i > 0) append(",")
            append("vec4($kx.0,$kz.0,${"%.6f".format(java.util.Locale.US, amp)},${"%.4f".format(java.util.Locale.US, r.nextFloat() * 6.283f)})")
        }
        append(");\n")
    } + """
// returns gradient.xy (slope per tile unit) and height
vec3 waves(vec2 p,float t){ vec3 o=vec3(0.0); for(int i=0;i<16;i++){ vec4 w=W[i]; float k=length(w.xy);
 float ph=6.2831853*dot(w.xy,p)+w.w-t*1.55*sqrt(k); o.z+=w.z*sin(ph); o.xy+=w.xy*6.2831853*w.z*cos(ph);} return o; }
"""

    val WAVE_FS = HEAD + WAVES + """
in vec2 vUv; uniform float uTime; out vec4 o;
void main(){ vec3 w=waves(vUv,uTime); o=vec4(w.xy*0.9+0.5,w.z*14.0+0.5,1.0); }"""

    /** A sheet of light refracted by the waves; brightness is how much the sheet got squeezed. */
    val CAUSTIC_VS = HEAD + WAVES + """
layout(location=0) in vec2 aPos; uniform float uTime; uniform float uDepth; out vec2 vOld; out vec2 vNew;
void main(){ vec2 p=aPos*1.3-0.15; vec3 w=waves(p,uTime); vOld=p; vNew=p-w.xy*uDepth; gl_Position=vec4(vNew*2.0-1.0,0.0,1.0); }"""
    val CAUSTIC_FS = HEAD + """
in vec2 vOld; in vec2 vNew; out vec4 o;
void main(){ float a=abs(determinant(mat2(dFdx(vOld),dFdy(vOld)))); float b=abs(determinant(mat2(dFdx(vNew),dFdy(vNew))));
 float i=min(a/max(b,1e-9),14.0); o=vec4(i*0.17); }"""

    // ------------------------------------------------------------------ texture baking

    /** R height, G cracks/cavities, B grain, A soft spots. Used as triplanar detail for every solid. */
    val DETAIL_FS = HEAD + NOISE + """
in vec2 vUv; out vec4 o;
void main(){ vec2 p=vUv*8.0; float h=tfbm(p,8.0); float w=tfbm(p*2.0+h*0.0,16.0);
 vec3 v=tvor(vUv*10.0,10.0,0.95); float crack=smoothstep(0.0,0.1,v.y-v.x+ (w-0.5)*0.18);
 float pit=smoothstep(0.32,0.12,tvor(vUv*28.0,28.0,0.9).x)*step(0.55,tnoise(p*1.0,8.0));
 o=vec4(clamp(h*0.75+w*0.35-pit*0.18-(1.0-crack)*0.12,0.0,1.0), crack*(1.0-pit*0.6), tnoise(vUv*256.0,256.0)*0.6+tnoise(vUv*128.0,128.0)*0.4, 1.0-smoothstep(0.1,0.5,tvor(vUv*16.0,16.0,0.9).x)); }"""

    /** Slopes of the detail relief: RG coarse stone relief, BA fine grain. */
    val DETAILN_FS = HEAD + NOISE + """
in vec2 vUv; out vec4 o;
float H(vec2 uv){ vec2 p=uv*8.0; float w=tfbm(p*2.0,16.0); vec3 v=tvor(uv*10.0,10.0,0.95); float crack=smoothstep(0.0,0.16,v.y-v.x+(w-0.5)*0.18); float pit=smoothstep(0.34,0.10,tvor(uv*28.0,28.0,0.9).x)*step(0.55,tnoise(p,8.0)); return tfbm(p,8.0)*0.9+w*0.35-pit*0.10-(1.0-crack)*0.10; }
float F(vec2 uv){ return tfbm(uv*32.0,32.0); }
void main(){ float e=1.0/512.0; vec2 a=vec2(H(vUv+vec2(e,0))-H(vUv-vec2(e,0)),H(vUv+vec2(0,e))-H(vUv-vec2(0,e)))/(2.0*e*16.0); vec2 b=vec2(F(vUv+vec2(e,0))-F(vUv-vec2(e,0)),F(vUv+vec2(0,e))-F(vUv-vec2(0,e)))/(2.0*e*40.0);
 o=vec4(clamp(a,-1.0,1.0)*0.5+0.5,clamp(b,-1.0,1.0)*0.5+0.5); }"""

    /** Tiling seabed. pass 0: colour (a = roughness), pass 1: normal.xy, height, sparkle. */
    val GROUND_FS = HEAD + NOISE + """
in vec2 vUv; uniform int uPass; uniform float uPat; uniform vec3 uBase; uniform vec3 uAcc; out vec4 o;
float bed(vec2 uv,out vec3 col,out float rough,out float sp){
 float n=tfbm(uv*6.0,6.0); sp=0.0; float h; rough=0.9;
 float g1=hash(floor(uv*1024.0)), g2=tnoise(uv*300.0,300.0);
 if(uPat<0.5||uPat>3.5||(uPat>1.5&&uPat<2.5)){
  // wind-less ripples left by the current + single grains
  float w=uv.y*9.0+ (tfbm(uv*3.0,3.0)-0.5)*2.6 + 0.25*sin(uv.x*12.566); float rp=sin(w*6.2831853); rp=0.5+0.5*rp; rp=pow(rp,1.35);
  h=rp*0.5*(0.55+0.6*n)+n*0.35+g2*0.055;
  col=mix(uBase,uAcc,0.18+0.42*(1.0-rp)*n+0.3*(n-0.45)); col*=0.86+0.28*g1; col=mix(col,col*0.45,step(0.965,g1)); col=mix(col,vec3(1.0,0.97,0.92),step(g1,0.03)*0.55);
  if(uPat>1.5&&uPat<2.5){ sp=step(0.988,g1); }
  // shell and coral crumbs
  vec3 v=tvor(uv*46.0,46.0,0.95); float keep=step(uPat>3.5?0.72:0.93,v.z); float sz=0.12+0.2*fract(v.z*37.0); float d=smoothstep(sz,sz*0.55,v.x)*keep;
  vec3 cc=mix(vec3(0.96,0.92,0.86),vec3(0.86,0.52,0.46),step(0.6,fract(v.z*91.0))*(uPat>3.5?0.9:0.35)); if(uPat>1.5&&uPat<2.5)cc*=0.35;
  col=mix(col,cc*(0.75+0.35*g2),d); h+=d*(0.16)*sqrt(max(0.0,1.0-v.x*v.x/(sz*sz)));
 } else {
  // rounded stones in two sizes
  float s=uPat<1.5?22.0:12.0; vec2 q=uv*s; q+=0.0; vec3 v=tvor(q,s,0.82); float e=v.y-v.x; float dome=smoothstep(0.0,0.62,e); dome=sqrt(dome);
  vec3 v2=tvor(uv*s*2.6,s*2.6,0.9); float dome2=sqrt(smoothstep(0.0,0.6,v2.y-v2.x));
  float big=step(0.30,v.z); h=mix(dome2*0.32,0.25+dome*0.75,big*smoothstep(0.02,0.1,e)); float id=big>0.5&&e>0.05?v.z:v2.z;
  float k=fract(id*17.3); col=mix(uBase,uAcc,k);
  if(uPat>2.5) { vec3 pal=0.55+0.4*cos(6.2831*(fract(id*7.7)*0.75+vec3(0.05,0.30,0.55))); col=mix(col,pal,0.62); }
  float vein=tfbm(uv*24.0+id*3.0*0.0,24.0); col*=0.62+0.75*vein; col=mix(col,vec3(0.9),smoothstep(0.62,0.66,tfbm(uv*12.0,12.0))*step(0.8,k)*0.5);
  col*=0.35+0.65*smoothstep(0.0,0.35,h); col*=0.93+0.14*g1; rough=0.55; h+=vein*0.05;
 }
 return h; }
void main(){ vec3 c; float r,s; float h=bed(vUv,c,r,s);
 if(uPass==0){ o=vec4(c,r); return; }
 float e=1.0/1024.0; vec3 a; float b,d; float hx=bed(fract(vUv+vec2(e,0)),a,b,d), hy=bed(fract(vUv+vec2(0,e)),a,b,d);
 vec2 g=clamp(vec2(hx-h,hy-h)*26.0*(uPat<0.5||uPat>3.5||(uPat>1.5&&uPat<2.5)?0.75:0.55),-1.0,1.0); o=vec4(-g*0.5+0.5,clamp(h,0.0,1.0),s); }"""

    /** Paints a fish skin or its fins. pass 0 colour+shine, 1 normal.xy+glow+rough, 2 fins colour+alpha. */
    val SKIN_FS = HEAD + NOISE + """
in vec2 vUv; out vec4 o; uniform int uPass; uniform int uPat; uniform int uFinPat;
uniform vec3 uBack,uBase,uBelly,uP1,uP2,uFin,uEdge,uTail; uniform float uScales; uniform float uRatio; uniform float uShine; uniform float uFinA; uniform float uSeed;
// imbricated scales: x = height, y = id, z = distance to the free edge
vec3 scales(vec2 p){ float r0=floor(p.x)-1.0; for(int i=0;i<4;i++){ float r=r0+float(i); float off=mod(r,2.0)*0.5; float c=floor(p.y-off)+0.5+off;
  vec2 d=vec2(p.x-r,(p.y-c)*1.18); float l=length(vec2(max(d.x,0.0),d.y)); if(l<1.08&&d.x>-0.6) return vec3(0.30+0.5*(l),hash(vec2(r,c)),1.08-l); } return vec3(0.0,0.5,1.0); }
float body(vec2 uv){ return smoothstep(0.17,0.25,uv.x+0.05*(uv.y-0.5)); }
float gill(vec2 uv){ float x=0.215+0.045*sin(clamp((uv.y-0.12)/0.75,0.0,1.0)*3.14159)-0.02*uv.y; return uv.x-x; }
float height(vec2 uv){
 float h=0.0; float b=body(uv);
 if(uScales>0.5){ vec2 p=vec2(uv.x*uScales,uv.y*uScales*uRatio); vec3 s=scales(p); h+=s.x*0.55*b*smoothstep(1.0,0.9,uv.x); h+=(noise(p*vec2(3.0,14.0))-0.5)*0.05*b; }
 else if(uPat==8){ // corydoras: two rows of armour plates
  float row=uv.y<0.5?0.0:1.0; float x=uv.x*26.0+abs(uv.y-0.5)*3.2; h+=(fract(x)*0.9)*b+smoothstep(0.03,0.0,abs(uv.y-0.5))*-0.4*b; }
 else if(uPat==21){ h+=fbm(uv*vec2(60.0,20.0))*0.35; }
 else if(uPat==19){ vec3 v=tvor(vec2(uv.x*70.0,uv.y*40.0),4096.0,0.8); h+=smoothstep(0.35,0.0,v.x)*0.55*b; }
 else { h+=fbm(uv*vec2(140.0,70.0))*0.22; }
 float g=gill(uv); float gm=smoothstep(0.06,0.16,uv.y)*smoothstep(0.97,0.86,uv.y); if(uPat!=20&&uPat!=21){ h+=smoothstep(-0.05,0.0,g)*smoothstep(0.004,-0.002,g)*0.9*gm; h-=smoothstep(0.012,0.0,abs(g-0.004))*0.5*gm; }
 // mouth crease, nostril, cheek
 float my=0.56+uv.x*0.9; if(uPat==20) my=0.52; h-=smoothstep(0.022,0.0,abs(uv.y-my))*smoothstep(uPat==20?0.13:0.062,0.03,uv.x)*1.2; h-=smoothstep(0.010,0.0,length((uv-vec2(0.055,0.30))*vec2(1.0,0.45)))*0.8;
 h-=smoothstep(0.006,0.0,abs(uv.y-(0.40+0.06*uv.x)))*b*0.25*step(0.35,fract(uv.x*uScales));
 return h; }
float bars(float x,float c,float w,float s){ return smoothstep(w+s,w,abs(x-c)); }
void paint(vec2 uv,out vec3 col,out float shine,out float glow){
 float x=uv.x, t=uv.y; float n=fbm(uv*vec2(14.0,7.0)+uSeed), n2=fbm(uv*vec2(46.0,22.0)+uSeed*2.0); float tt=t+(n-0.5)*0.16;
 col=mix(uBack,uBase,smoothstep(0.05,0.42,tt)); col=mix(col,uBelly,smoothstep(0.52,0.9,tt)); shine=uShine; glow=0.0;
 if(uPat==1){ col=mix(col,uP1,smoothstep(0.5,0.72,n)*0.45*(1.0-t)); col=mix(col,uP2,smoothstep(0.6,0.95,t)*0.5); shine*=0.85+0.3*n2; }
 else if(uPat==2){ float y=t-0.30+0.05*x; float st=smoothstep(0.115,0.075,abs(y-0.02))*smoothstep(0.03,0.09,x)*smoothstep(0.93,0.84,x); col=mix(col,uP1*(0.75+0.5*n2),st); glow=st;
   float red=smoothstep(0.42,0.50,t)*smoothstep(0.86,0.70,t+0.12*(1.0-x))*smoothstep(0.42,0.52,x); col=mix(col,uP2,red*0.95); shine=mix(shine,0.25,red); glow=max(glow,red*0.45); }
 else if(uPat==3){ float b=smoothstep(0.54,0.62,fbm(uv*vec2(7.0,3.5)+uSeed*5.0)); col=mix(col,uP1,b*0.75*smoothstep(0.25,0.5,x)); float b2=smoothstep(0.60,0.66,fbm(uv*vec2(9.0,5.0)+uSeed*9.0+4.0)); col=mix(col,uP2,b2*0.8*smoothstep(0.35,0.6,x)); float sp=smoothstep(0.045,0.03,length((uv-vec2(0.62,0.42))*vec2(1.0,0.45))); col=mix(col,vec3(0.03),sp); }
 else if(uPat==4){ float w=0.0; for(int i=0;i<4;i++){ float c=0.17+float(i)*0.155; w=max(w,smoothstep(0.05,0.034,abs(t-c-(n-0.5)*0.02))); } w*=smoothstep(0.08,0.2,x); col=mix(col,uP1,w*0.93); col=mix(col,uP2,(1.0-w)*0.45*smoothstep(0.1,0.3,x)*(1.0-smoothstep(0.7,0.9,t))); }
 else if(uPat==5){ float wob=(n-0.5)*0.02; float a=bars(x+0.05*(t-0.5)*(t-0.5)*4.0-0.05+wob,0.205,0.040,0.004), b=bars(x-0.045*exp(-pow((t-0.55)*4.0,2.0))+wob,0.545,0.046,0.004), c=bars(x+wob,0.945,0.030,0.004);
   float a2=bars(x+0.05*(t-0.5)*(t-0.5)*4.0-0.05+wob,0.205,0.060,0.006), b2=bars(x-0.045*exp(-pow((t-0.55)*4.0,2.0))+wob,0.545,0.066,0.006), c2=bars(x+wob,0.945,0.05,0.006);
   col*=0.92+0.2*n2; col=mix(col,uP2,max(a2,max(b2,c2))); col=mix(col,uP1*(0.93+0.1*n2),max(a,max(b,c))); }
 else if(uPat==6){ float w=(n-0.5)*0.04; float b=max(max(bars(x+w-0.03*t,0.165,0.016,0.018),bars(x+w,0.42,0.030,0.03)),max(bars(x+w,0.70,0.036,0.03),bars(x+w,0.96,0.02,0.02))); col=mix(col,uP1,b*0.92); col=mix(col,uP2,smoothstep(0.35,0.0,t)*smoothstep(0.3,0.05,x)*0.45); col*=0.93+0.15*n2; }
 else if(uPat==7){ col=mix(col,uP1,smoothstep(0.45,0.75,n2)*0.42*smoothstep(0.2,0.4,x)); col*=mix(0.45,1.0,smoothstep(0.02,0.24,x)); glow=0.25*n2; }
 else if(uPat==8){ float sp=smoothstep(0.60,0.68,fbm(uv*vec2(26.0,12.0)+uSeed)); col=mix(col,uP1,sp*0.85*(1.0-smoothstep(0.7,0.9,t))); float side=smoothstep(0.3,0.0,abs(t-0.42)); col=mix(col,uP2,side*0.35*smoothstep(0.2,0.3,x)); }
 else if(uPat==9){ // blue tang palette mark
   float top=smoothstep(0.20,0.16,t+0.10*sin(x*3.1)-0.10)*smoothstep(0.17,0.24,x); float arc=bars(t,0.40+0.20*sin((x-0.30)*3.6),0.050,0.012)*smoothstep(0.22,0.30,x)*smoothstep(1.0,0.9,x);
   float bk=smoothstep(0.42,0.36,t)*smoothstep(0.2,0.3,x); float hole=smoothstep(0.17,0.13,length((uv-vec2(0.50,0.33))*vec2(0.62,1.0))); float m=max(top,max(arc,bk*(1.0-hole))); m*=smoothstep(0.995,0.95,x+0.12*abs(t-0.45)); col=mix(col,uP1,m*0.96);
   float yel=smoothstep(0.80,0.98,x-abs(t-0.45)*0.42); col=mix(col,uP2,yel); col*=0.94+0.12*n2; }
 else if(uPat==10){ float m=fbm(vec2(x*4.2,t*1.5)+uSeed*3.7); float red=smoothstep(0.50,0.525,m)*smoothstep(0.92,0.62,t); float bl=smoothstep(0.615,0.63,fbm(vec2(x*6.5,t*2.4)+uSeed*8.3+7.0))*smoothstep(0.7,0.4,t); col=mix(col,uP1*(0.88+0.24*n2),red*0.96); if(uSeed<2.5) col=mix(col,uP2,bl*0.93); }
 else if(uPat==11){ float k=smoothstep(0.40,0.62,x+(n-0.5)*0.22); vec3 f=mix(uP1,uBase,smoothstep(0.1,0.6,t)); vec3 q=mix(uP2,uP2*1.15,t); col=mix(f,q,k); col=mix(col,uBelly,smoothstep(0.72,0.95,t)*0.6); float ln=smoothstep(0.35,0.0,abs(fract(t*9.0)-0.5)); col=mix(col,col*1.35,ln*0.3); }
 else if(uPat==12){ vec2 q=uv*vec2(9.0,6.0); q+=2.2*vec2(fbm(q*0.7+uSeed),fbm(q*0.7+5.0)); float w=sin(q.y*7.0+q.x*1.7); float l=smoothstep(0.25,0.62,w); float where=smoothstep(0.02,0.1,x)*(0.35+0.65*smoothstep(0.32,0.5,abs(t-0.5)+0.25*smoothstep(0.35,0.1,x))); col=mix(col,uP1,l*0.9*max(where,0.25)); glow=l*where*0.5;
   float b=0.0; for(int i=0;i<8;i++){ b=max(b,bars(x+(n-0.5)*0.02,0.165+float(i)*0.112,0.012,0.022)*(i==0?1.0:0.42)); } col=mix(col,uP2,b*0.8); }
 else if(uPat==13){ float ln=smoothstep(0.42,0.5,abs(fract((x*0.65+(t-0.5)*0.55)*15.0)-0.5)); col=mix(col,uP1,ln*0.32*smoothstep(0.24,0.35,x)*smoothstep(0.92,0.7,x)); float eyeb=bars(x-0.02*(t-0.5),0.205,0.030,0.006); col=mix(col,uP1,eyeb*0.95); col=mix(col,vec3(0.95),bars(x-0.02*(t-0.5),0.256,0.012,0.006)*0.8); vec2 e=(uv-vec2(0.84,0.20))*vec2(1.0,0.62); float r=length(e); col=mix(col,uP2,smoothstep(0.082,0.076,r)); col=mix(col,uP1,smoothstep(0.066,0.060,r)); col*=0.95+0.1*n2; }
 else if(uPat==14){ float k=x+(n-0.5)*0.06; float d=smoothstep(0.42,0.62,k); vec3 v=tvor(vec2(x*46.0,t*24.0),4096.0,0.7); float dots=step(v.x,0.42*smoothstep(0.36,0.62,k)*1.4); col=mix(col,uP2,max(smoothstep(0.55,0.66,k),dots*step(0.36,k))); col=mix(col,vec3(0.10,0.02,0.2),smoothstep(0.02,0.0,abs(t-(0.34-(x-0.13)*0.3)))*smoothstep(0.24,0.1,x)*0.7); }
 else if(uPat==15){ float w=x+(n-0.5)*0.05+0.04*sin(t*7.0); float s=sin(w*62.0); float thin=smoothstep(0.55,0.75,sin(w*62.0+1.57)); col=mix(uBack,uP1,smoothstep(0.10,0.30,s)); col=mix(col,uBase,thin*0.6); col=mix(col,uBelly,smoothstep(0.75,1.0,t)*0.6); col*=0.85+0.28*n2; }
 else if(uPat==16){ vec2 q=uv*vec2(5.2,3.4); q+=1.35*vec2(fbm(q+uSeed),fbm(q+9.0)); float w=sin(q.x*5.2+sin(q.y*4.4)*1.5); float o1=smoothstep(0.38,0.52,w), e1=smoothstep(0.24,0.36,w)*(1.0-o1); col=mix(uBase,uBack,n); col=mix(col,uBelly,smoothstep(0.6,0.95,t)*0.7); col=mix(col,vec3(0.02,0.05,0.22),e1); col=mix(col,uP1,o1); vec3 v=tvor(vec2(x*34.0,t*18.0),4096.0,0.8); float hd=smoothstep(0.27,0.18,x); col=mix(col,uP2*1.3,smoothstep(0.26,0.16,v.x)*hd); glow=(1.0-o1)*0.3; }
 else if(uPat==17){ float ph=0.0; vec2 q=vec2(x*15.0,0.0); float cx=(floor(q.x)+0.5)/15.0; ph=smoothstep(0.018,0.010,length(vec2(x-cx,(t-0.80)*0.36))); ph=max(ph,smoothstep(0.015,0.008,length(vec2(x-cx,(t-0.62-0.04*sin(cx*20.0))*0.36)))*step(0.24,x)); ph*=step(0.1,x); col=mix(col,vec3(0.75,1.0,0.95),ph); glow=ph; shine*=1.0-ph; }
 else if(uPat==18){ float w=smoothstep(0.50,0.60,fbm(vec2(x*5.0,t*2.0)+uSeed*3.0+fbm(uv*6.0))); col=mix(col,uP1,w*0.75); float w2=smoothstep(0.58,0.66,fbm(vec2(x*6.0,t*2.6)+11.0)); col=mix(col,uP2,w2*0.6); glow=0.22+0.7*w+0.5*w2; }
 else if(uPat==19){ vec3 v=tvor(vec2(x*9.0+n,t*7.0+n),4096.0,0.75); float s=smoothstep(0.42,0.34,v.x)*smoothstep(0.62,0.48,t); col=mix(col,uP1,s*0.92); col=mix(col,uP2,smoothstep(0.5,0.44,t)*(1.0-s)*0.3); }
 else if(uPat==20){ float f=smoothstep(0.66,0.72,noise(uv*vec2(120.0,60.0)))*0.35; col=mix(col,uBack*0.7,f*(1.0-t)); col=mix(col,uP1,smoothstep(0.10,0.24,x)*smoothstep(0.34,0.24,x)*0.12); }
 else if(uPat==21){ float r=fract(x*30.0); col=mix(uBack,uBase,smoothstep(0.0,0.5,r)); col=mix(col,uBelly,smoothstep(0.55,0.95,t)*0.6); col=mix(col,uP2,smoothstep(0.24,0.14,tvor(vec2(x*60.0,t*14.0),4096.0,0.8).x)*0.45); col*=0.8+0.4*n2; }
 // everyday wear: gill shade, lips, tiny pigment
 if(uPat!=20&&uPat!=21){ float g=gill(uv); col*=1.0-0.35*smoothstep(0.012,0.0,abs(g-0.003))*smoothstep(0.1,0.2,t)*smoothstep(0.95,0.85,t); }
 float eyed=0.0; col*=1.0-0.35*smoothstep(0.02,0.0,abs(t-(0.56+x*0.9)))*smoothstep(0.06,0.03,x);
 if(uScales>0.5){ vec2 p=vec2(uv.x*uScales,uv.y*uScales*uRatio); vec3 s=scales(p); float b=body(uv); col*=mix(1.0,0.80+0.34*smoothstep(0.0,0.35,s.z),b*0.85); col*=mix(1.0,0.90+0.22*s.y,b); shine*=mix(0.8,0.7+0.6*s.y,b); }
 col*=0.95+0.1*hash(floor(uv*vec2(900.0,450.0)));
}
void main(){ vec2 uv=vUv;
 if(uPass==0){ vec3 c; float s,g; paint(uv,c,s,g); o=vec4(clamp(c,0.0,1.0),clamp(s,0.0,1.0)); return; }
 if(uPass==1){ vec3 c; float s,g; paint(uv,c,s,g); vec2 e=vec2(1.0/1024.0,1.0/512.0); float h=height(uv); float dx=height(uv+vec2(e.x,0.0))-h, dy=height(uv+vec2(0.0,e.y))-h;
  o=vec4(clamp(vec2(-dx,-dy)*1.6,-1.0,1.0)*0.5+0.5,clamp(g,0.0,1.0),mix(0.62,0.30,s)); return; }
 // fins: lower half = median and paired fins, upper half = tail
 bool tail=uv.y>0.5; float u=uv.x; float v=fract(uv.y*2.0); vec3 base=tail?uTail:uFin; float nr=tail?26.0:20.0;
 float wob=(noise(vec2(u*5.0,v*nr*0.5))-0.5)*0.25; float r1=abs(fract(v*nr+wob)-0.5)*2.0; float r2=abs(fract(v*nr*2.0+wob)-0.5)*2.0; float r3=abs(fract(v*nr*4.0+wob)-0.5)*2.0;
 float ray=smoothstep(0.62,0.92,r1)*(1.0-smoothstep(0.35,0.6,u)); ray=max(ray,smoothstep(0.62,0.92,r2)*smoothstep(0.25,0.5,u)*(1.0-smoothstep(0.75,0.95,u))); ray=max(ray,smoothstep(0.6,0.95,r3)*smoothstep(0.6,0.85,u));
 float seg=0.75+0.25*step(0.25,fract(u*42.0)); float n=fbm(vec2(u*6.0,v*9.0)+uSeed); vec3 c=mix(base,uEdge,smoothstep(0.35,1.0,u)*0.55+ (n-0.5)*0.35); c*=0.78+0.32*(1.0-ray)+0.1*n; float a=mix(uFinA*(0.62+0.4*n),min(1.0,uFinA+0.28),ray*seg);
 if(uFinPat==1){ float e=smoothstep(0.76,0.84,u+(n-0.5)*0.06); c=mix(base*(0.85+0.3*n),vec3(0.03,0.025,0.03),e); float w=smoothstep(0.955,0.975,u); c=mix(c,vec3(0.95),w*0.7); if(tail){ c=mix(c,vec3(0.97),smoothstep(0.14,0.10,u)); } a=max(a,0.92*(1.0-0.5*w)); }
 else if(uFinPat==2){ if(tail){ vec3 q=tvor(vec2(u*7.0,v*7.0)+n*0.8,4096.0,0.9); float s=smoothstep(0.40,0.30,q.x)*step(0.35,q.z); c=mix(c,uP2,s*0.85); float s2=smoothstep(0.24,0.17,q.x)*step(0.55,q.z); c=mix(c,vec3(0.05),s2*0.8); c=mix(c,c*0.35,smoothstep(0.93,0.98,u)); } }
 else if(uFinPat==3){ if(tail){ float e=smoothstep(0.80,0.93,abs(v-0.5)*2.0); c=mix(uTail,vec3(0.03),e); } else c=mix(base,vec3(0.03,0.03,0.06),smoothstep(0.78,0.9,u)); a=0.96; }
 else if(uFinPat==4){ c=mix(c,uEdge,ray*0.65); c*=0.75+0.55*smoothstep(0.2,0.9,u); a*=0.8+0.25*n; }
 else if(uFinPat==5){ float b=smoothstep(0.35,0.65,sin(u*17.0+n*3.0+v*2.0)); c=mix(c,vec3(0.10,0.09,0.10),b*0.38); }
 else if(uFinPat==6){ float b=smoothstep(0.2,0.5,sin(u*20.0+n*6.0+v*5.0)); c=mix(c,uEdge,b*0.8); c=mix(c,uP1,smoothstep(0.90,0.96,u)); }
 else if(uFinPat==7){ float b=smoothstep(0.1,0.35,sin((tail?v:u)*26.0)); c=mix(c,uP1,b*0.75); a=max(a,b*0.7); }
 else if(uFinPat==8){ float b=smoothstep(0.15,0.4,sin(u*34.0+n*4.0)); c=mix(uEdge,vec3(0.96,0.88,0.80),b); a=mix(a*0.75,0.95,ray); }
 else if(uFinPat==9){ c=mix(base,uEdge,u*0.6)*(0.85+0.3*n); a=0.85; }
 if(tail){ float fl=smoothstep(0.17,0.03,u+0.05*(1.0-ray)+0.05*(n-0.5)); vec3 flesh=mix(uBack,uBase,smoothstep(0.1,0.45,v)); flesh=mix(flesh,uBelly,smoothstep(0.6,0.95,v)*0.7); if(uPat==9||uPat==11||uPat==14||uPat==16) flesh=uTail; c=mix(c,flesh,fl); }
 // worn, slightly irregular margin
 float edge=1.0-0.045*noise(vec2(v*70.0,uSeed))-0.02*noise(vec2(v*23.0,2.0)); a*=smoothstep(edge,edge-0.03,u); a*=smoothstep(0.0,0.012,v)*smoothstep(1.0,0.988,v);
 a=mix(1.0,a,smoothstep(0.0,0.10,u)); o=vec4(clamp(c,0.0,1.0),clamp(a,0.0,1.0)); }"""

    // ------------------------------------------------------------------ shared lighting

    private const val LIGHT_UNIFORMS = """
uniform mat4 uVP; uniform mat4 uShadowM; uniform vec3 uSunDir; uniform vec3 uSun; uniform vec3 uAmbUp; uniform vec3 uAmbDn; uniform vec3 uFront;
uniform vec3 uSigma; uniform vec3 uTop; uniform vec3 uDeep; uniform float uTime; uniform float uNight; uniform float uFlash; uniform float uCausK;
"""
    private val LIGHT = """
uniform sampler2D uCaus; uniform sampler2DShadow uShadow;
vec3 lin(vec3 c){ return c*c*(0.3*c+0.7); }
float shadow(vec3 P,vec3 N){ vec4 s=uShadowM*vec4(P+N*0.012,1.0); vec3 q=s.xyz*0.5+0.5; if(q.x<0.0||q.x>1.0||q.y<0.0||q.y>1.0||q.z>1.0) return 1.0; q.z-=0.0022;
 float r=1.6/1024.0; float a=0.0; a+=texture(uShadow,q+vec3(-r,-0.4*r,0)); a+=texture(uShadow,q+vec3(r,0.4*r,0)); a+=texture(uShadow,q+vec3(-0.4*r,r,0)); a+=texture(uShadow,q+vec3(0.4*r,-r,0)); a+=texture(uShadow,q); return a*0.2; }
vec2 causUv(vec3 P){ return (P.xz-uSunDir.xz/uSunDir.y*P.y)/TILE_K; }
vec3 caustic(vec3 P,float b){ vec2 u=causUv(P); float d=0.0018; return vec3(texture(uCaus,u+vec2(d,0),b).r,texture(uCaus,u,b).r,texture(uCaus,u-vec2(d,0.3*d),b).r)*5.88; }
vec3 waterCol(vec3 dir){ float t=clamp(dir.y*1.9+0.42,0.0,1.0); t=t*t*(3.0-2.0*t); vec3 c=mix(uDeep,uTop,t); float s=max(dot(dir,normalize(vec3(uSunDir.x,uSunDir.y*0.35,-1.6))),0.0); return c*(0.80+0.55*pow(s,10.0)); }
vec3 fog(vec3 c,vec3 P){ float d=max(0.0,length(P)-1.75); vec3 T=exp(-d*uSigma); return c*T+waterCol(normalize(P))*(1.0-exp(-d*(uSigma+0.20))); }
vec3 shade(vec3 P,vec3 N,vec3 V,vec3 alb,float rough,vec3 F0,float wrap,float ao,float causB){
 float sh=shadow(P,N); float ndl=dot(N,uSunDir); float dif=clamp((ndl+wrap)/(1.0+wrap),0.0,1.0); vec3 at=exp(-max(0.0,SURF_K-P.y)*uSigma*0.9);
 vec3 c=caustic(P,causB); vec3 sun=uSun*at*mix(vec3(1.0),c,uCausK*clamp(N.y*0.75+0.40,0.12,1.0))*mix(0.10,1.0,sh);
 vec3 amb=mix(uAmbDn,uAmbUp,N.y*0.5+0.5)*ao; float fr=clamp(dot(N,normalize(vec3(0.15,0.25,1.0))),0.0,1.0);
 vec3 H=normalize(uSunDir+V); float ndh=max(dot(N,H),0.0), ndv=max(dot(N,V),0.05); float a=rough*rough; a*=a; float D=a/(3.14159*pow(ndh*ndh*(a-1.0)+1.0,2.0)); float k=rough*0.5+0.1; float G=1.0/((ndv*(1.0-k)+k)*(max(ndl,0.05)*(1.0-k)+k)*4.0);
 vec3 F=F0+(1.0-F0)*pow(1.0-max(dot(V,H),0.0),5.0); vec3 spec=min(vec3(6.0),D*G*F)*max(ndl,0.0)*sun;
 vec3 H2=normalize(normalize(vec3(-0.25,0.55,1.0))+V); float nh2=max(dot(N,H2),0.0); vec3 spec2=F0*uFront*pow(nh2,mix(90.0,10.0,rough))*mix(2.4,0.4,rough)*ao;
 vec3 R=reflect(-V,N); vec3 env=mix(uDeep,uTop*1.3,clamp(R.y*0.8+0.45,0.0,1.0)); vec3 fe=F0+(max(vec3(1.0-rough),F0)-F0)*pow(1.0-ndv,5.0);
 return alb*(sun*dif+amb+uFront*fr*ao)+spec+spec2+env*fe*ao*(1.0-rough*0.55)+uFlash*alb*0.8; }
"""

    private fun lit(s: String) = LIGHT_UNIFORMS + LIGHT.replace("TILE_K", "%.4f".format(java.util.Locale.US, TILE)).replace("SURF_K", "%.4f".format(java.util.Locale.US, SURF_Y)) + s

    // ------------------------------------------------------------------ fish

    private const val FISH_DEFORM = """
layout(location=0) in vec3 aPos; layout(location=1) in vec3 aNrm; layout(location=2) in vec2 aUv; layout(location=3) in vec3 aCol; layout(location=4) in vec3 aAux;
uniform mat4 uModel; uniform vec4 uSwim; uniform vec2 uTurn; uniform float uMode;
// uSwim: phase, amplitude, flap phase, stiffness start
void deform(inout vec3 p,inout vec3 n){ float part=aAux.x, flex=aAux.y;
 if(uMode<0.5){ float s=clamp(0.5-p.x,0.0,1.25); float env=0.045+0.955*pow(max(0.0,(s-uSwim.w)/(1.0-uSwim.w)),1.7)+0.05*(1.0-s)*(1.0-s); float a=uSwim.y; float ph=uSwim.x-s*4.4;
  float off=a*env*sin(ph); float ds=0.01; float env2=0.045+0.955*pow(max(0.0,(s+ds-uSwim.w)/(1.0-uSwim.w)),1.7)+0.05*(1.0-s-ds)*(1.0-s-ds); float slope=(a*env2*sin(ph-ds*4.4)-off)/ds;
  if(part>0.5&&part<1.5) { p.z+=flex*sin(uSwim.z*0.8-s*9.0+flex*6.0)*0.30; }
  else if(part>5.5){ p.z+=flex*sin(uSwim.x-4.4*s-1.1-flex*2.2)*a*2.1; p.z+=flex*sin(uSwim.z*0.6+p.y*14.0)*0.05; }
  else if(part>2.5&&part<3.5){ float f=sin(uSwim.z+aUv.y*1.6)*0.55+0.1; p.z+=aAux.z*flex*f*0.75; p.x+=flex*cos(uSwim.z+aUv.y*1.6)*0.45; p.y+=flex*sin(uSwim.z*1.0+0.8)*0.3; }
  float bend=uTurn.x*(s-0.35)*(s-0.35)*sign(s-0.35);
  float c=1.0/sqrt(1.0+slope*slope); vec3 q=p; p.x=0.5-s+ (q.z)*slope*c; p.x+= (q.x-(0.5-s)); p.z=q.z*c+off+bend; vec3 m=n; n.x=m.x*c+m.z*slope*c; n.z=m.z*c-m.x*slope*c; n=normalize(n);
 } else if(uMode<1.5){ // jellyfish: the rim leads, tentacles trail
  float pu=uSwim.x; if(part>3.5&&part<4.5){ float k=flex*flex; float c=sin(pu-flex*0.9); p.xz*=1.0+0.17*k*c; p.y+=-0.055*k*c+0.02*sin(pu); }
  else { float k=flex; float c=sin(pu-1.0-k*2.4); p.xz*=1.0+0.13*c*(1.0-k*0.4); p.x+=k*k*0.085*sin(uSwim.z*0.35-k*5.0+aAux.z*9.0); p.z+=k*k*0.07*cos(uSwim.z*0.3-k*4.4+aAux.z*5.0); p.y+=-0.05*c*(1.0-k)+0.03*k*c; }
 } else { // seahorse
  if(part>0.5&&part<1.5) p.z+=flex*sin(uSwim.z*4.0+p.y*60.0)*0.5; else if(part>2.5&&part<3.5) p.z+=aAux.z*flex*sin(uSwim.z*4.0)*0.6;
  float t=max(0.0,-p.y-0.05); p.x+=t*t*0.25*sin(uSwim.z*0.35); p.z+=t*t*0.35*sin(uSwim.z*0.27+1.0); }
}
"""
    val FISH_VS = HEAD + LIGHT_UNIFORMS + FISH_DEFORM + """
out vec3 vP; out vec3 vN; out vec2 vUv; out vec3 vAux; out vec3 vL; out float vTint;
void main(){ vec3 p=aPos,n=aNrm; deform(p,n); vec4 w=uModel*vec4(p,1.0); vP=w.xyz; vN=mat3(uModel)*n; vAux=aAux; vL=aPos; vTint=aCol.r;
 float part=aAux.x; if(part<0.5) vUv=vec2(uMode>1.5?aUv.x:pow(aUv.x,1.35),1.0-abs(aUv.y*2.0-1.0)); else if(part>5.5) vUv=vec2(aUv.x,0.5+0.002+aUv.y*0.496); else if(part>0.5&&part<1.5||part>2.5&&part<3.5) vUv=vec2(aUv.x,0.002+aUv.y*0.496); else vUv=aUv;
 gl_Position=uVP*w; }"""

    val FISH_FS = HEAD + lit("""
in vec3 vP; in vec3 vN; in vec2 vUv; in vec3 vAux; in vec3 vL; in float vTint; out vec4 o;
uniform sampler2D uSkin; uniform sampler2D uNorm; uniform sampler2D uFinT; uniform vec3 uGlow; uniform float uGlowAmt; uniform vec3 uEye; uniform float uAlpha; uniform float uBias; uniform vec3 uTintA; uniform vec3 uTintB;
vec3 nmap(vec3 N,vec3 p,vec2 uv,vec2 m){ vec3 a=dFdx(p),b=dFdy(p); vec2 c=dFdx(uv),d=dFdy(uv); vec3 bp=cross(b,N),ap=cross(N,a); vec3 T=bp*c.x+ap*d.x, B=bp*c.y+ap*d.y; float k=inversesqrt(max(max(dot(T,T),dot(B,B)),1e-20)); float z=sqrt(max(0.05,1.0-dot(m,m))); return normalize(T*k*m.x+B*k*m.y+N*z); }
void main(){ vec3 V=normalize(-vP); vec3 N=normalize(vN); float part=vAux.x; if(dot(N,V)<0.0) N=-N; vec3 col; float a=1.0;
 if(part<0.5){ vec4 s=texture(uSkin,vUv,uBias); vec4 m=texture(uNorm,vUv,uBias); vec3 alb=lin(s.rgb); vec3 Nb=nmap(N,vP,vUv,(m.xy*2.0-1.0)*1.25);
  float ndv=max(dot(Nb,V),0.0); // guanine crystals: thin-film colours that slide with the view angle
  vec3 film=0.5+0.5*cos(6.2831*(vec3(0.0,0.33,0.67)+ndv*1.25+vUv.x*0.6+vUv.y*0.35)); vec3 F0=mix(vec3(0.03),alb*0.62+film*0.09,s.a*0.52); alb=pow(alb,vec3(1.18));
  col=shade(vP,Nb,V,alb*mix(0.74,0.60,s.a*0.62),m.a,F0,0.12,1.0,1.0);
  col+=alb*uAmbUp*0.25*pow(1.0-ndv,3.0); col+=uGlow*uGlowAmt*(m.b*1.1*(0.4+dot(alb,vec3(0.5)))+0.10*dot(alb,vec3(0.4))); col+=lin(s.rgb)*m.b*0.25*(1.0-uNight);
 } else if(part>1.5&&part<2.5){ // eye: iris under a clear cornea
  float r=vUv.x; float an=vUv.y*6.2831; float ir=0.72+0.28*sin(an*23.0+sin(an*7.0)*2.0); vec3 iris=lin(uEye)*(0.55+0.75*ir)*smoothstep(0.98,0.70,r); iris=mix(iris,vec3(0.9,0.8,0.55)*0.6,smoothstep(0.06,0.0,abs(r-0.50))*0.7);
  vec3 c=mix(vec3(0.004),iris,smoothstep(0.44,0.485,r)); c=mix(c,vec3(0.01),smoothstep(0.86,0.96,r)); col=shade(vP,N,V,c,0.12,vec3(0.05),0.35,1.0,2.0); vec3 R=reflect(-V,N); col+=vec3(1.5,1.6,1.6)*smoothstep(0.90,0.965,dot(R,normalize(vec3(uSunDir.x*0.8-0.1,0.72,0.62))))*(uSun+uFront*0.7)*0.8; col+=uGlow*uGlowAmt*iris*0.5;
 } else { vec4 f=texture(uFinT,vUv,uBias); if(vTint>0.985&&vTint<0.995){ f=vec4(uTintB,1.0); } vec3 alb=lin(f.rgb); a=f.a; float ndv=abs(dot(N,V)); a=mix(a,min(1.0,a*1.5),pow(1.0-ndv,2.0)); a*=uAlpha; if(a<0.01) discard;
  col=shade(vP,N,V,pow(alb,vec3(1.15))*0.66,0.38,vec3(0.04),0.75,1.0,1.0); float back=clamp(dot(-N,uSunDir)*0.5+0.5,0.0,1.0); vec3 at=exp(-max(0.0,0.455-vP.y)*uSigma); col+=alb*uSun*at*back*0.30; col+=uGlow*uGlowAmt*(0.25+0.6*dot(alb,vec3(0.33)));
 }
 o=vec4(fog(col,vP),a); }""")

    val JELLY_FS = HEAD + lit("""
in vec3 vP; in vec3 vN; in vec2 vUv; in vec3 vAux; in vec3 vL; in float vTint; out vec4 o; uniform vec3 uGlow; uniform float uGlowAmt; uniform vec3 uTintA; uniform vec3 uTintB; uniform float uAlpha;
void main(){ vec3 V=normalize(-vP); vec3 N=normalize(vN); if(dot(N,V)<0.0) N=-N; float ndv=dot(N,V); vec3 A=lin(uTintA),B=lin(uTintB); float rim=pow(1.0-ndv,2.2); float a; vec3 c;
 float an=atan(vL.z,vL.x); if(vAux.x<4.5){ if(vAux.z>0.5){ c=B*1.1; a=0.62; } else { float rad=0.5+0.5*cos(an*16.0); float k=vAux.y; c=mix(A,B,0.25*rad*k+0.35*smoothstep(0.86,1.0,k)); a=0.13+0.62*rim+0.12*rad*k*k+0.28*smoothstep(0.88,1.0,k); a+=0.05*sin(k*60.0)*k; } }
 else { c=mix(A,B,0.45*vAux.z); a=mix(0.42,0.12,vAux.y)*(0.6+0.7*rim); if(vAux.z<0.7) a=0.38*(1.0-0.7*vAux.y); }
 vec3 col=shade(vP,N,V,c,0.18,vec3(0.05),0.9,1.0,1.5); col+=c*uSun*0.35*(0.4+rim); col+=mix(uGlow,c,0.35)*uGlowAmt*(0.35+1.9*rim+0.5*vAux.z);
 o=vec4(fog(col,vP),clamp(a,0.0,0.95)*uAlpha); }""")

    // ------------------------------------------------------------------ decor

    private const val DECOR_DEFORM = """
layout(location=0) in vec3 aPos; layout(location=1) in vec3 aNrm; layout(location=2) in vec2 aUv; layout(location=3) in vec3 aCol; layout(location=4) in vec3 aAux;
uniform mat4 uModel; uniform vec3 uSway; // amount, phase, kind(1=tentacles)
void sway(inout vec3 p){ float k=aAux.y*uSway.x; float t=uTime; float ph=uSway.y+p.x*2.2+p.z*1.7; float surge=sin(t*0.62+uSway.y*0.3)*0.75+sin(t*0.27+1.3)*0.5;
 p.x+=k*(surge+0.35*sin(t*1.5+ph-p.y*4.0)+0.12*sin(t*3.1+ph*2.3)); p.z+=k*0.6*(sin(t*0.8+ph*1.3-p.y*3.0)+0.3*sin(t*2.1+ph)); p.y-=k*k*0.55; }
"""
    val DECOR_VS = HEAD + LIGHT_UNIFORMS + DECOR_DEFORM + """
uniform float uScale; out vec3 vP; out vec3 vN; out vec2 vUv; out vec3 vC; out vec3 vAux; out vec3 vL;
void main(){ vec3 p=aPos; sway(p); vec4 w=uModel*vec4(p,1.0); vP=w.xyz; vN=mat3(uModel)*aNrm; vUv=aUv; vC=aCol; vAux=aAux; vL=aPos*uScale; gl_Position=uVP*w; }"""

    val DECOR_FS = HEAD + lit("""
in vec3 vP; in vec3 vN; in vec2 vUv; in vec3 vC; in vec3 vAux; in vec3 vL; out vec4 o; uniform sampler2D uDetail; uniform sampler2D uDetailN; uniform mat4 uModel; uniform vec3 uGlow; uniform float uGlowAmt; uniform float uScaleF; uniform float uSel; uniform float uMoss; uniform vec3 uSandCol;
vec4 tri(vec3 p,vec3 n){ vec3 b=pow(abs(n),vec3(4.0)); b/=dot(b,vec3(1.0)); return texture(uDetail,p.zy)*b.x+texture(uDetail,p.xz)*b.y+texture(uDetail,p.xy)*b.z; }
vec3 nL; // normal in model space, for the projection weights
vec3 relief(vec3 N,float coarse,float fine){ vec3 b=pow(abs(nL),vec3(4.0)); b/=dot(b,vec3(1.0)); vec3 p=vL*4.2,q=vL*13.0;
 vec2 x=(texture(uDetailN,p.zy).xy*2.0-1.0)*coarse+(texture(uDetailN,q.zy).zw*2.0-1.0)*fine, y=(texture(uDetailN,p.xz).xy*2.0-1.0)*coarse+(texture(uDetailN,q.xz).zw*2.0-1.0)*fine, z=(texture(uDetailN,p.xy).xy*2.0-1.0)*coarse+(texture(uDetailN,q.xy).zw*2.0-1.0)*fine;
 vec3 g=b.x*vec3(0.0,x.y,x.x)+b.y*vec3(y.x,0.0,y.y)+b.z*vec3(z.x,z.y,0.0); g=mat3(uModel)*g/length(uModel[1].xyz); return normalize(N-(g-dot(g,N)*N)); }
void main(){ vec3 V=normalize(-vP); vec3 N0=normalize(vN); if(dot(N0,V)<0.0) N0=-N0; vec3 N=N0; float mat=vAux.x; vec3 alb=lin(vC); float ao=vAux.z, rough=0.85, wrap=0.1; vec3 F0=vec3(0.03); vec3 em=vec3(0.0); float th=0.0;
 nL=normalize(transpose(mat3(uModel))*N0); vec4 d=tri(vL*4.2,nL); vec4 d2=tri(vL*13.0,nL);
 if(mat<0.5){ // rock with crevices, lime spots and algae on the lit side
  alb*=0.45+0.95*d.r; alb*=mix(0.45,1.0,d.g); alb*=0.75+0.5*d2.b; alb=mix(alb,vec3(0.55,0.52,0.46),smoothstep(0.62,0.8,d2.a*d.r*1.5)*0.35); alb=mix(alb,vec3(0.36,0.14,0.20),smoothstep(0.56,0.70,d.a+0.4*d2.r-0.2)*0.22);
  float mo=smoothstep(0.35,0.85,N0.y+(d.r-0.5)*1.5)*uMoss; alb=mix(alb,mix(vec3(0.045,0.10,0.018),vec3(0.16,0.25,0.05),d2.r),mo*0.85); N=relief(N0,1.5,0.7); rough=0.74; }
 else if(mat<1.5){ float vein=smoothstep(0.10,0.0,abs(vUv.y-0.5)); float side=smoothstep(0.75,1.0,abs(fract(vUv.x*9.0-abs(vUv.y-0.5)*3.0)-0.5)*2.0); alb*=0.75+0.5*d.r; alb=mix(alb,alb*1.7+vec3(0.01,0.02,0.0),vein*0.5); alb*=1.0-0.18*side; alb=mix(alb,vec3(0.16,0.11,0.04),smoothstep(0.66,0.8,d.r+0.25*vUv.x)*0.5); rough=0.42; wrap=0.45; th=0.75; N=relief(N0,0.25,0.25); }
 else if(mat<2.5){ float po=smoothstep(0.35,0.75,d2.a); alb*=0.62+0.55*d.r; alb=mix(alb,min(alb*1.7+0.06,vec3(1.0)),po*0.55); N=relief(N0,0.35,1.1); rough=0.7; wrap=0.4; th=0.25; }
 else if(mat<3.5){ float g=texture(uDetail,vec2(vUv.x*1.5,vUv.y*7.0)).r; float g2=texture(uDetail,vec2(vUv.x*4.0,vUv.y*22.0)).r; alb*=0.35+0.9*g; alb*=0.7+0.6*g2; alb=mix(alb,vec3(0.07,0.10,0.03),smoothstep(0.4,0.9,N0.y+(d.r-0.5))*0.4*uMoss); N=relief(N0,0.18,0.9); rough=0.82; }
 else if(mat<4.5){ alb*=0.7+0.5*d2.r; float tar=smoothstep(0.55,0.35,d.r); F0=mix(alb*1.3,vec3(0.04),tar*0.7); alb*=mix(0.35,0.8,tar); alb=mix(alb,vec3(0.05,0.16,0.12),tar*0.35); rough=mix(0.28,0.7,tar); N=relief(N0,0.15,0.35); }
 else if(mat<5.5){ alb*=0.6+0.65*d.r; alb*=mix(0.88,1.0,d.g); alb=mix(alb,vec3(0.07,0.12,0.04),smoothstep(0.35,0.95,N0.y*0.7+(d.r-0.35)*1.3)*uMoss*0.7); alb=mix(alb,alb*0.45,smoothstep(0.5,0.8,d2.a*(1.2-ao))*0.7); N=relief(N0,0.20,0.75); rough=0.8; }
 else if(mat<6.5){ float f=pow(1.0-max(dot(N0,V),0.0),1.6); alb*=0.5+0.5*d.r; rough=0.08; F0=vec3(0.09); em=lin(vC)*(0.10+0.5*f+0.35*d.r*d.r); wrap=0.6; th=0.6; }
 else if(mat<7.5){ alb*=0.75+0.4*d2.r; vec3 fl=0.5+0.5*cos(6.2831*(vec3(0.0,0.33,0.67)+dot(N0,V)*1.4)); F0=0.05+0.10*fl; rough=0.34; N=relief(N0,0.12,0.3); }
 else if(mat<8.5){ float f=1.0-max(dot(N0,V),0.0); alb*=0.8+0.3*d2.r; em=alb*uSun*0.14*f; rough=0.3; wrap=0.8; th=0.8; }
 else if(mat<9.5){ em=alb*(0.35+3.2*uNight); alb*=0.4; rough=0.2; }
 else { float fz=d2.r*0.6+d2.b*0.6; alb*=0.35+1.1*fz; N=relief(N0,0.4,1.4); rough=0.95; wrap=0.35; alb+=alb*pow(1.0-max(dot(N0,V),0.0),2.0)*0.9; }
 vec3 col=shade(vP,N,V,alb,rough,F0,wrap,ao,0.0);
 if(th>0.0){ vec3 at=exp(-max(0.0,0.455-vP.y)*uSigma); float b=clamp(dot(-N,uSunDir)*0.6+0.4,0.0,1.0); col+=alb*vec3(1.1,1.15,0.6)*uSun*at*b*th*0.55*shadow(vP,-N)*mix(vec3(1.0),caustic(vP,1.0),uCausK); }
 col+=em; col+=mix(uGlow,lin(vC),0.55)*uGlowAmt*(0.05+0.75*smoothstep(0.15,0.95,vL.y/uScaleF)*(0.35+d2.a+d.r*0.5))*(0.35+0.65*pow(1.0-max(dot(N,V),0.0),0.8))*(mat>1.5&&mat<2.5||mat>7.5&&mat<8.5||mat<1.5&&mat>0.5?1.0:0.18);
 col+=uSel*vec3(0.10,0.42,0.50)*(0.35+0.65*pow(1.0-max(dot(N0,V),0.0),1.5))*(0.7+0.3*sin(uTime*6.0));
 o=vec4(fog(col,vP),1.0); }""")

    // ------------------------------------------------------------------ seabed

    val GROUND_VS = HEAD + LIGHT_UNIFORMS + """
layout(location=0) in vec3 aPos; layout(location=1) in vec3 aNrm; layout(location=4) in vec3 aAux; out vec3 vP; out vec3 vN; out float vAo;
void main(){ vP=aPos; vN=aNrm; vAo=aAux.z; gl_Position=uVP*vec4(aPos,1.0); }"""
    val GROUND_FS2 = HEAD + lit("""
in vec3 vP; in vec3 vN; in float vAo; out vec4 o; uniform sampler2D uBed; uniform sampler2D uBedN; uniform sampler2D uDetail; uniform vec4 uBlob[40]; uniform int uBlobs;
void main(){ vec3 V=normalize(-vP); vec3 N0=normalize(vN); vec2 uv=vP.xz/0.95; vec2 uv2=mat2(0.8,-0.6,0.6,0.8)*vP.xz/2.3; vec4 c=texture(uBed,uv); vec4 n=texture(uBedN,uv); vec4 c2=texture(uBed,uv2); vec4 n2=texture(uBedN,uv2); float k=smoothstep(0.35,0.65,texture(uDetail,vP.xz*0.21).r); vec3 alb=lin(mix(c.rgb,c2.rgb,k*0.55)); vec2 nn=mix(n.xy,n2.xy,k*0.5)*2.0-1.0;
 float big=texture(uDetail,vP.xz*0.33+0.3).r; alb*=0.72+0.55*big; vec3 N=normalize(N0+vec3(nn.x,0.0,-nn.y)*0.85); float ao=vAo*(0.70+0.42*n.z);
 for(int i=0;i<uBlobs;i++){ vec4 b=uBlob[i]; vec2 d=(vP.xz-b.xy)/b.z; ao*=1.0-b.w*exp(-dot(d,d)*2.2); }
 vec3 col=shade(vP,N,V,alb,c.a,vec3(0.03),0.12,ao,0.0); col*=0.25+0.75*ao; if(n.a>0.2){ float tw=pow(0.5+0.5*sin(uTime*2.0+vP.x*190.0+vP.z*130.0),6.0); col+=vec3(0.9,0.95,1.1)*n.a*tw*1.4*(uSun+uFront*0.5); }
 o=vec4(fog(col,vP),1.0); }""")

    // ------------------------------------------------------------------ water: backdrop and the surface seen from below

    val SKY_FS = HEAD + lit("""
in vec2 vUv; out vec4 o; uniform vec2 uHalf; void main(){ vec3 dir=normalize(vec3((vUv*2.0-1.0)*uHalf,-1.0)); o=vec4(waterCol(dir)+uFlash*uTop*0.8,1.0); }""")

    val SURF_VS = HEAD + LIGHT_UNIFORMS + """
layout(location=0) in vec2 aPos; uniform float uWide; out vec3 vP; void main(){ float d=mix(1.2,16.0,pow(aPos.y,2.2)); vP=vec3((aPos.x*2.0-1.0)*uWide*d,SURF_K,-d); gl_Position=uVP*vec4(vP,1.0); }""".replace("SURF_K", "%.4f".format(java.util.Locale.US, SURF_Y))
    val SURF_FS = HEAD + lit("""
in vec3 vP; out vec4 o; uniform sampler2D uWave; uniform vec4 uRip[6]; uniform vec3 uSandCol; uniform vec3 uSky;
void main(){ vec2 g=(texture(uWave,vP.xz/1.5).xy-0.5)/0.9; vec2 g2=(texture(uWave,vP.zx/3.9+0.37).xy-0.5)/0.9; vec2 s=g*0.75+g2*0.65;
 for(int i=0;i<6;i++){ vec4 r=uRip[i]; if(r.y>4.0) continue; vec2 d=vP.xz-vec2(r.x,r.w); float l=length(d)+1e-4; float f=r.y*0.42; float w=exp(-pow((l-f)*9.0,2.0))*exp(-r.y*1.1)*r.z; s+=d/l*sin((l-f)*70.0)*w*0.55; }
 vec3 V=normalize(vP); vec3 N=normalize(vec3(-s.x,-1.0,-s.y)); float cs=max(dot(-V,N),0.0); float eta=1.333; float k=1.0-eta*eta*(1.0-cs*cs);
 vec3 R=reflect(V,N); float down=clamp(-R.y*2.2,0.0,1.0); vec3 refl=mix(waterCol(normalize(vec3(R.x,R.y*0.6,R.z))),lin(uSandCol)*(uSun*0.30+uAmbUp*0.5),down*0.22)*0.92; vec3 col=refl; // total internal reflection mirrors the reef
 float win=smoothstep(-0.04,0.20,k); vec3 T=normalize(V*eta+N*(eta*cs-sqrt(max(k,0.0)))); float sunv=pow(max(dot(T,uSunDir),0.0),60.0); vec3 sky=uSky*(0.75+0.5*max(T.y,0.0))+uSun*sunv*7.0; col=mix(col,sky,win);
 float gl=pow(clamp(length(s)*0.95,0.0,1.0),2.6); col+=uSky*gl*0.55; o=vec4(fog(col,vP)+uFlash*0.5,1.0); }""")

    // ------------------------------------------------------------------ particles (bubbles, snow, food, puffs)

    val PART_VS = HEAD + LIGHT_UNIFORMS + """
layout(location=0) in vec4 aP; layout(location=1) in vec4 aC; uniform float uPx; out vec4 vC; out vec3 vP; out float vA; out float vRot;
void main(){ vP=aP.xyz; vC=aC; vec4 c=uVP*vec4(aP.xyz,1.0); gl_Position=c; float a=abs(aP.w); gl_PointSize=clamp(a*uPx/max(-aP.z,0.3),1.0,220.0); vA=min(1.0,a*uPx/max(-aP.z,0.3)); vRot=fract(aP.x*7.31+aP.y*0.0)*6.28; }"""
    val PART_FS = HEAD + lit("""
in vec4 vC; in vec3 vP; in float vA; in float vRot; out vec4 o; uniform float uAdd;
void main(){ vec2 q=gl_PointCoord*2.0-1.0; q.y=-q.y; float kind=floor(vC.a+0.001); float fa=clamp(fract(vC.a)*1.02,0.0,1.0); float d=length(q); vec3 col; float a;
 if(kind<0.5){ if(d>1.0)discard; a=exp(-d*d*3.6)*fa*vA; col=vC.rgb; }
 else if(kind<1.5){ // air bubble: a tiny lens, bright rim, mirrored sun and a dark lower edge
  q.x*=1.0+0.10*sin(uTime*9.0+vRot); q.y*=1.08+0.08*sin(uTime*8.0+vRot*2.0); d=length(q); if(d>1.0)discard; vec3 N=vec3(q,sqrt(1.0-d*d)); vec3 V=normalize(-vP); float f=pow(1.0-N.z,2.4); vec3 R=reflect(-V,N);
  vec3 up=uTop*1.7+uSun*0.25, dn=uDeep*0.7; vec3 env=mix(dn,up,smoothstep(-0.35,0.75,R.y)); vec3 rf=mix(up,dn,smoothstep(-0.7,0.7,q.y)); col=mix(rf,env,clamp(f*1.3,0.0,1.0)); float sp=pow(max(dot(N,normalize(vec3(-0.35,0.62,0.70))),0.0),90.0)+0.45*pow(max(dot(N,normalize(vec3(0.42,-0.55,0.72))),0.0),40.0); col+=(uSun+uFront*0.6+uAmbUp)*sp*2.2; a=clamp(0.10+f*1.05+sp,0.0,1.0)*smoothstep(1.0,0.93,d)*vA; col*=1.0+vC.r*0.0; }
 else if(kind<2.5){ float c=cos(vRot),s=sin(vRot); q=mat2(c,-s,s,c)*q; q.y*=1.35; d=length(q)+0.12*sin(atan(q.y,q.x)*5.0+vRot*3.0); if(d>1.0)discard; vec3 N=normalize(vec3(q,sqrt(max(0.0,1.0-d*d))+0.1)); col=shade(vP,N,normalize(-vP),lin(vC.rgb),0.8,vec3(0.03),0.3,1.0,1.0); a=smoothstep(1.0,0.86,d)*fa; }
 else { if(d>1.0)discard; a=pow(1.0-d,1.4)*fa; col=lin(vC.rgb)*(uSun*0.5+uAmbUp); }
 if(uAdd>0.5) o=vec4(col*a*exp(-max(0.0,-vP.z-1.75)*uSigma),0.0); else o=vec4(fog(col,vP),a); }""")

    // ------------------------------------------------------------------ depth only

    val SHADOW_FISH_VS = HEAD + "uniform mat4 uVP; uniform float uTime;\n" + FISH_DEFORM + "void main(){ vec3 p=aPos,n=aNrm; deform(p,n); gl_Position=uVP*uModel*vec4(p,1.0); }"
    val SHADOW_DECOR_VS = HEAD + "uniform mat4 uVP; uniform float uTime;\n" + DECOR_DEFORM + "void main(){ vec3 p=aPos; sway(p); gl_Position=uVP*uModel*vec4(p,1.0); }"
    const val SHADOW_FS = "#version 300 es\nprecision mediump float; void main(){}"

    // ------------------------------------------------------------------ post

    /** Light shafts: walks from the glass into the water, asking the caustic sheet and the shadow map how bright each step is. */
    val RAYS_FS = HEAD + lit("""
in vec2 vUv; out vec4 o; uniform vec2 uHalf; uniform sampler2D uDepthT; uniform vec2 uNF; uniform float uSteps;
void main(){ vec3 dir=vec3((vUv*2.0-1.0)*uHalf,-1.0); float zb=texture(uDepthT,vUv).r*2.0-1.0; float far=2.0*uNF.x*uNF.y/(uNF.y+uNF.x-zb*(uNF.y-uNF.x)); float end=min(far,7.5); float st=1.25; float n=uSteps; float j=fract(52.9829189*fract(dot(gl_FragCoord.xy,vec2(0.06711056,0.00583715)))); vec3 acc=vec3(0.0); float dl=(end-st)/n;
 if(dl>0.0) for(float i=0.0;i<n;i+=1.0){ float d=st+(i+j)*dl; vec3 P=dir*d; if(P.y>0.455||P.y<-0.6) continue; float c=textureLod(uCaus,causUv(P)*0.62,3.0).r*5.88; c=max(0.0,c-0.80); c=c*1.25; vec4 s=uShadowM*vec4(P,1.0); vec3 q=s.xyz*0.5+0.5; float sh=1.0; if(q.x>0.0&&q.x<1.0&&q.y>0.0&&q.y<1.0) sh=texture(uShadow,vec3(q.xy,min(q.z,0.999)-0.002)); acc+=c*sh*exp(-(0.455-P.y)*(uSigma*1.1+0.75))*exp(-max(0.0,d-1.75)*(uSigma+0.12)); }
 o=vec4(acc*uSun*(end-st)/n*0.17,1.0); }""")

    val BRIGHT_FS = HEAD + """
in vec2 vUv; out vec4 o; uniform sampler2D uT; uniform vec2 uTx; uniform float uThr;
void main(){ vec3 c=vec3(0.0); c+=min(texture(uT,vUv+uTx*vec2(-1,-1)).rgb,vec3(9.0)); c+=min(texture(uT,vUv+uTx*vec2(1,-1)).rgb,vec3(9.0)); c+=min(texture(uT,vUv+uTx*vec2(-1,1)).rgb,vec3(9.0)); c+=min(texture(uT,vUv+uTx*vec2(1,1)).rgb,vec3(9.0)); c*=0.25;
 float l=max(c.r,max(c.g,c.b)); o=vec4(uThr>0.0?c*smoothstep(uThr,uThr*2.2,l):c,1.0); }"""
    val BLUR_FS = HEAD + """
in vec2 vUv; out vec4 o; uniform sampler2D uT; uniform vec2 uTx;
void main(){ vec3 c=texture(uT,vUv).rgb*0.227; c+=(texture(uT,vUv+uTx*1.385).rgb+texture(uT,vUv-uTx*1.385).rgb)*0.316; c+=(texture(uT,vUv+uTx*3.231).rgb+texture(uT,vUv-uTx*3.231).rgb)*0.0703; o=vec4(c,1.0); }"""

    val THUMB_FS = HEAD + """
in vec2 vUv; out vec4 o; uniform sampler2D uT; void main(){ vec4 s=texture(uT,vUv); vec3 c=s.a>0.003?s.rgb/s.a:vec3(0.0); c*=0.95; c=clamp((c*(2.51*c+0.03))/(c*(2.43*c+0.59)+0.14),0.0,1.0); c=pow(c,vec3(1.0/2.2)); o=vec4(c*clamp(s.a,0.0,1.0),s.a); }"""

    val COMPOSITE_FS = HEAD + NOISE + """
in vec2 vUv; out vec4 o; uniform sampler2D uScene,uSoft,uBloom1,uBloom2,uRays,uDepthT; uniform vec2 uNF; uniform float uTime,uAspect,uRain,uVig,uFlash,uSunset,uDim,uExp,uNight,uDof,uHdr; uniform vec2 uTx;
vec3 rainLayer(vec2 uv,float t){ vec2 asp=vec2(uAspect,1.0); vec3 r0=vec3(0.0); for(int k=0;k<2;k++){ float s=k==0?11.0:19.0; vec2 g=uv*asp*s; vec2 id=floor(g); vec2 f=fract(g)-0.5; float h=hash(id+float(k)*9.0); vec2 c=(hash2(id+3.1)-0.5)*0.56; float life=fract(t*0.06+h*13.0); float r=(0.045+0.13*pow(hash(id+1.9),2.5))*smoothstep(0.0,0.06,life)*smoothstep(1.0,0.5,life); vec2 d=f-c; d.y*=0.85; float l=length(d); if(h>0.52&&l<r){ float z=sqrt(max(0.0,1.0-l*l/(r*r))); r0.xy+=-d/r*(1.0-z)*0.055; r0.z=max(r0.z,1.0-z); } }
 float cols=7.0; float gx=uv.x*uAspect*cols; float cc=floor(gx); float hc=hash(vec2(cc,7.0)); if(hc>0.4){ float yp=1.15-fract(t*(0.10+0.16*hc)+hc*5.0)*1.3; float cx=(cc+0.5+sin(uv.y*19.0+hc*10.0)*0.10)/(uAspect*cols); vec2 dv=vec2((uv.x-cx)*uAspect,(uv.y-yp)*0.72); float rr=0.011+0.008*hc; float l=length(dv); if(l<rr){ float z=sqrt(1.0-l*l/(rr*rr)); r0.xy+=-dv/rr*(1.0-z)*0.07; r0.z=max(r0.z,1.0-z);} float tr=smoothstep(0.0035,0.0,abs(dv.x))*step(yp,uv.y)*smoothstep(0.4,0.0,uv.y-yp); r0.xy+=vec2(-dv.x*2.0,0.0)*tr; r0.z+=tr*0.10; } return r0; }
vec3 aces(vec3 x){ return clamp((x*(2.51*x+0.03))/(x*(2.43*x+0.59)+0.14),0.0,1.0); }
float dist(vec2 uv){ float z=texture(uDepthT,uv).r*2.0-1.0; return 2.0*uNF.x*uNF.y/(uNF.y+uNF.x-z*(uNF.y-uNF.x)); }
void main(){ vec2 uv=vUv; vec3 r=vec3(0.0); if(uRain>0.01) r=rainLayer(uv,uTime)*uRain; uv+=r.xy;
 vec2 q=vUv-0.5; vec2 ca=q*dot(q,q)*0.0045; vec3 c; c.r=texture(uScene,uv+ca).r; c.g=texture(uScene,uv).g; c.b=texture(uScene,uv-ca).b;
 vec3 e=texture(uScene,uv+vec2(uTx.x,0)).rgb+texture(uScene,uv-vec2(uTx.x,0)).rgb+texture(uScene,uv+vec2(0,uTx.y)).rgb+texture(uScene,uv-vec2(0,uTx.y)).rgb; c=max(vec3(0.0),c+clamp((c*4.0-e)*0.10,-0.08,0.08));
 float d=dist(uv); float blur=clamp(smoothstep(3.6,7.0,d)*uDof,0.0,1.0); c=mix(c,texture(uSoft,uv).rgb,blur);
 c+=texture(uRays,uv).rgb;
 c+=texture(uBloom1,uv).rgb*0.20+texture(uBloom2,uv).rgb*0.20; c=c*(1.0-0.35*r.z*smoothstep(0.55,1.0,r.z))+vec3(0.35)*smoothstep(0.030,0.045,-r.x+r.y*1.2)*(0.25+0.75*(1.0-uNight))*uRain; c*=uExp; c+=uFlash*vec3(0.10,0.12,0.16);
 c*=1.0-dot(q*vec2(1.0,0.85),q*vec2(1.0,0.85))*uVig; c=aces(c); c=pow(c,vec3(1.0/2.2)); c=mix(c,c*c*(3.0-2.0*c),0.42); float l=dot(c,vec3(0.3,0.59,0.11)); c=mix(vec3(l),c,1.14); c=mix(c,c*vec3(1.05,0.97,0.92),uSunset*0.35);
 // faint reflection of the room on the front glass
 float gl=smoothstep(0.02,0.0,abs(vUv.x*1.15+vUv.y*0.32-0.20))*0.012+smoothstep(0.07,0.0,abs(vUv.x*1.15+vUv.y*0.32-0.29))*0.010; c+=gl*(1.0-uNight*0.7);
 c*=uDim; c+=(hash(vUv*vec2(1234.0,987.0)+fract(uTime))-0.5)*(1.6/255.0); o=vec4(c,1.0); }"""
}
