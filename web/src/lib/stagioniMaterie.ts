// Di che cosa è pieno il campo col tema scuro (app-materiali-stagioni-31-12; Franz 31/12: «materiale riempitivo della barra di testo con le altre tre stagioni
// nello stesso stile dell'estate»). Inverno: una lastra di ghiaccio che si appanna e si spanna col mouse. Primavera: la terra sotto il prato, che bagnata fa crescere le radici. Autunno: il
// sottobosco, con le foglie che si scostano. Ogni materiale si ritira dalle parole e dai tasti (`zitto`), così il testo si legge come senza.
import type { Mondo, Sguardo } from './stagioniScene'
import * as Q from './stagioniDettagli'
import { alone, caso, cerchio, dosso, FERMA, figura, foglio, lim, linea, liscio, scelto, tela, tra, verticale, type G } from './stagioniPenna'

export type Materia = { dopo: number; passo(dt: number, t: number, v: Sguardo | null): void; sotto(g: G, t: number, v: Sguardo): void; sopra(g: G, t: number, v: Sguardo): void; tocca(x: number, y: number, vx: number, vy: number): void; tasto(x: number): void; soffio(): void }

/** Quanto un punto del campo sta sotto le parole o i tasti: 1 lì, 0 dove il materiale è libero. Lo stesso conto è in `COMUNE`, per la scheda grafica. */
export const zitto = (v: Sguardo, X: number) => Math.max(1 - liscio(v.parole.x1 + 10, v.parole.x1 + 96, X), .97 * liscio(v.tasti.dx - 48, v.tasti.dx + 4, X))

const COMUNE = `#version 300 es
precision highp float;
uniform vec2 o;uniform float z,h,w,F,t,l,u;uniform vec4 q,s;uniform sampler2D M,S,B;out vec4 esce;
float caso(vec2 p){p=fract(p*vec2(.1031,.1030)+.13);p+=dot(p,p.yx+33.33);return fract((p.x+p.y)*p.x*7.13);}
vec2 caso2(vec2 p){vec3 a=fract(vec3(p.xyx)*vec3(.1031,.1030,.0973));a+=dot(a,a.yzx+33.33);return fract((a.xx+a.yz)*a.zy);}
float rumore(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(caso2(i).x,caso2(i+vec2(1,0)).x,f.x),mix(caso2(i+vec2(0,1)).x,caso2(i+vec2(1,1)).x,f.x),f.y);}
float nubi(vec2 p){float a=.5,k=0.;for(int i=0;i<4;i++){k+=a*rumore(p);p=mat2(1.6,1.2,-1.2,1.6)*p+3.7;a*=.5;}return k/.9375;}
vec4 celle(vec2 p){vec2 i=floor(p),f=fract(p),d=vec2(0);float m=9.,n=0.;for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){vec2 g=vec2(x,y),r=caso2(i+g+.5),c=g+.5+.42*(r*2.-1.)-f;float k=dot(c,c);if(k<m){m=k;n=fract(r.x*7.7+r.y*3.1);d=c;}}return vec4(sqrt(m),n,-d);}
float zitto(vec2 P){float n=nubi(P*vec2(.026,.055)+17.);return max(1.-smoothstep(q.y+10.,q.y+64.+96.*n,P.x),.97*smoothstep(q.w-58.-46.*n,q.w+4.,P.x));}
vec3 quieto(vec3 C,vec2 P,float libero,float parole){float L=dot(C*C,vec3(.2126,.7152,.0722)),m=mix(libero,parole,zitto(P));return C*inversesqrt(1.+L/m);}
vec2 qui(){return vec2(gl_FragCoord.x/z+o.x,(h-gl_FragCoord.y)/z+o.y);}
`

const GHIACCIO = COMUNE + `
void main(){vec2 P=qui(),um=P/vec2(w,F),us=(P-s.xy)/s.zw;float m=texture(M,um).r,n1=nubi(P*.07),n2=rumore(P*.8+7.),n3=rumore(P*3.3);
float gx=texture(M,um+vec2(2./w,0)).r-texture(M,um-vec2(2./w,0)).r,gy=texture(M,um+vec2(0,2./F)).r-texture(M,um-vec2(0,2./F)).r;vec2 gr=vec2(gx,gy);
float a=smoothstep(.26,.66,m+(n1-.5)*.26+(n2-.5)*.10),orlo=smoothstep(.05,.30,length(gr))*(1.-abs(2.*a-1.));
vec3 lum=vec3(.2126,.7152,.0722),am=vec3(1.,.61,.25)*u;float d=P.x-l,b=exp(-pow(d/(50.+P.y*1.5),2.))*exp(-P.y/70.),an=atan(d,P.y+24.),ra=.52+.48*sin(an*21.+sin(an*8.)*2.4);
vec3 net=texture(S,us+gr*3.6/s.zw).rgb,sof=textureLod(S,us,log2(max(1.,z*7.))).rgb;net=mix(vec3(dot(net,lum)),net,1.12)*1.12+am*b*(.60*ra+1.7*dot(net,lum));
vec2 br=texture(B,us).rg,e=vec2(.30)/s.zw;float me=max(.05,1.-.72*max(1.-smoothstep(q.y+10.,q.y+96.,P.x),.85*smoothstep(q.w-48.,q.w+4.,P.x))-.74*exp(-pow(d/52.,2.))),nata=br.g/max(br.r,.03),nate=smoothstep(nata*.52+.20,nata*.52+.36,m/me)*smoothstep(.12,.72,max(m,me)),felce=br.r*nate,ril=(texture(B,us+e).r-texture(B,us-e).r)*nate;vec4 cr=celle(P*.66+n2*.6);float bril=step(.90,cr.y)*pow(.5+.5*sin(t*1.9+cr.y*211.),12.)*(1.-smoothstep(.05,.34,cr.x));
float alb=.44+.26*n1+.09*n3+.20*(cr.y-.5)-.13*smoothstep(.34,.62,cr.x)+.98*felce+.62*ril;vec3 app=sof*.30+alb*(vec3(.400,.520,.655)+am*b*.80)+bril*(vec3(.75,.88,1.)+am*b);
vec3 C=mix(net,app,a);vec2 ci=floor(P/3.4),cf=fract(P/3.4)-.5,rc=caso2(ci),cp=(caso2(ci+4.)-.5)*.5;float vv=step(.34,rc.y)*smoothstep(.02,.16,length(gr))*(1.-smoothstep(.55,.95,a)),dg=length(cf-cp),rr=.10+.24*rc.x*rc.x,go=(1.-smoothstep(rr-.07,rr+.02,dg))*vv;
C=mix(C,net*.72+vec3(.02,.04,.06),go);C+=vec3(.80,.92,1.)*(1.-smoothstep(.02,.10,length(cf-cp+vec2(.08,.11)*(rr/.2))))*vv*.75;
C+=(vec3(.50,.66,.82)+am*b)*orlo*.42;C*=mix(1.08,.84,smoothstep(0.,F,P.y));
esce=vec4(quieto(C,P,.44,.026),1.);}`

const TERRA = COMUNE + `
void main(){vec2 P=qui(),um=P/vec2(w,F),L=vec2(-.5,-.86);float b=texture(M,um).r,g1=nubi(P*vec2(.021,.048)),g2=rumore(P*.17);
float yy=P.y+(g1-.5)*17.+(g2-.5)*4.,k1=smoothstep(8.,15.,yy),k2=smoothstep(F*.58,F*.58+10.,yy);
vec3 C=mix(mix(vec3(.170,.120,.086),vec3(.352,.232,.146),k1),vec3(.470,.298,.168),k2);
vec4 a=celle(P/2.2),c=celle(P/5.3+3.),d=celle(P/12.5+9.);
C*=max(.12,1.+.55*dot(a.zw,L)-.45*smoothstep(.36,.80,a.x)+.42*(a.y-.5));
C*=max(.12,1.+.62*dot(c.zw,L)-.50*smoothstep(.40,.82,c.x)+.40*(c.y-.5));
C*=max(.12,1.+.42*dot(d.zw,L)-.34*smoothstep(.44,.86,d.x)+.30*(d.y-.5));
vec4 e=celle(P/21.+vec2(4.,1.7));float si=step(.56,e.y)*smoothstep(7.,13.,P.y),r0=.17+.23*fract(e.y*17.3);vec2 ez=e.zw*vec2(1.,1.28);float an=atan(ez.y,ez.x),rr=r0*(1.+.13*sin(an*3.+e.y*40.)+.07*sin(an*5.+e.y*90.)),dl=length(ez),lis=1.6/(21.*z);
vec2 om=(e.zw-vec2(.015,.05))*vec2(1.,1.28);C*=1.-.62*si*(1.-smoothstep(rr,rr+.10,length(om)));
vec3 N=normalize(vec3(ez/rr,sqrt(max(0.,1.-dl*dl/(rr*rr)))+.30));float lu=max(0.,dot(N,normalize(vec3(-.45,-.78,.55)))),tp=fract(e.y*31.7);
vec3 pi=tp<.34?vec3(.42,.43,.46):tp<.62?vec3(.50,.39,.28):tp<.82?vec3(.44,.23,.16):vec3(.62,.58,.52);pi*=(.20+.98*lu)*(.84+.32*rumore(P*1.6))*(.90+.22*rumore(P*6.));pi+=vec3(.5)*pow(lu,18.)*.35;
C=mix(C,pi,si*(1.-smoothstep(rr-lis,rr+lis,dl)));
float B=smoothstep(.10,.58,b+(g2-.5)*.26+(c.y-.5)*.16),lc=pow(clamp(.5+1.15*dot(a.zw,L),0.,1.),10.)*step(.45,a.y)+.8*pow(clamp(.5+.95*dot(c.zw,L),0.,1.),16.);
C=mix(C,C*vec3(.50,.45,.42)+vec3(.74,.80,.80)*lc*.80+vec3(.13,.13,.12)*smoothstep(.45,.8,g1)*.35,B);
float dt=length((P-vec2(l,F*.54))*vec2(.72,1.));C+=C*vec3(3.3,2.1,1.05)*exp(-max(0.,dt-10.)/12.)*u+vec3(1.,.62,.26)*.04*exp(-dt/30.)*u;
C*=mix(1.05,.70,smoothstep(F*.35,F,P.y));esce=vec4(quieto(C*.88,P,.15,.021),1.);}`

const SUOLO = COMUNE + `
void main(){vec2 P=qui(),um=P/vec2(w,F),L=vec2(-.5,-.86);float g1=nubi(P*vec2(.03,.06));
vec3 C=mix(vec3(.262,.172,.116),vec3(.150,.098,.074),smoothstep(0.,F,P.y))*(.72+.56*g1);vec4 a=celle(P/2.6),c=celle(P/7.2+3.);
float cr=max(.12,1.+.44*dot(a.zw,L)-.38*smoothstep(.38,.82,a.x)+.34*(a.y-.5))*max(.12,1.+.5*dot(c.zw,L)-.42*smoothstep(.42,.84,c.x)+.3*(c.y-.5));C*=cr;
float al=exp(-pow((P.x-l)/(80.+P.y*1.3),2.))*exp(-P.y/60.),lc=pow(clamp(.5+1.15*dot(a.zw,L),0.,1.),10.)*step(.55,a.y);C+=vec3(1.,.58,.20)*u*al*(.05+.26*cr)+vec3(1.,.74,.46)*lc*(al*.9*u+.06);
esce=vec4(quieto(C,P,.20,.026),1.);}`

type Lastra = { c: HTMLCanvasElement; x: number; y: number; w: number; h: number; n: number }
/** La scheda grafica dei tre materiali: una tela sola, un programma per materiale. Torna false se il browser non ha WebGL 2: allora resta il disegno fermo. */
const scheda = (() => {
  let c: HTMLCanvasElement | null = null, gl: WebGL2RenderingContext | null = null, persa = false, mt: WebGLTexture | null = null, st: WebGLTexture | null = null, bt: WebGLTexture | null = null, ultima = -1, ultimaB = -1, misura = ''
  const pronti = new Map<string, { p: WebGLProgram; u: Map<string, WebGLUniformLocation | null> } | null>()
  const apri = () => {
    c = document.createElement('canvas'); gl = c.getContext('webgl2', { preserveDrawingBuffer: true, antialias: false }); if (!gl) { persa = true; return }
    c.addEventListener('webglcontextlost', () => { c = null; gl = null; pronti.clear(); ultima = ultimaB = -1; misura = '' })
    gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW); gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0)
    mt = nuova(0, gl.LINEAR); bt = nuova(2, gl.LINEAR); gl.pixelStorei(gl.UNPACK_ALIGNMENT, 1)
  }
  const nuova = (i: number, min: number) => { const x = gl!.createTexture(); gl!.activeTexture(gl!.TEXTURE0 + i); gl!.bindTexture(gl!.TEXTURE_2D, x); for (const [k, v] of [[gl!.TEXTURE_WRAP_S, gl!.CLAMP_TO_EDGE], [gl!.TEXTURE_WRAP_T, gl!.CLAMP_TO_EDGE], [gl!.TEXTURE_MAG_FILTER, gl!.LINEAR], [gl!.TEXTURE_MIN_FILTER, min]]) gl!.texParameteri(gl!.TEXTURE_2D, k, v); return x }
  // Ogni misura ha la sua texture, coi livelli già prenotati: nel pannello di Plasma (QtWebEngine), cambiando misura a una texture già usata, `generateMipmap` dava
  // GL_INVALID_OPERATION e la terra restava senza livelli (31/12, 1.799 righe d'errore in due ore).
  const lastraSu = (l: Lastra) => {
    const o = gl!, { width: w, height: h } = l.c, m = `${w}x${h}`
    if (m !== misura) { o.deleteTexture(st); st = nuova(1, o.LINEAR_MIPMAP_LINEAR); o.texStorage2D(o.TEXTURE_2D, 1 + Math.floor(Math.log2(Math.max(w, h))), o.RGBA8, w, h); misura = m }
    o.texSubImage2D(o.TEXTURE_2D, 0, 0, 0, o.RGBA, o.UNSIGNED_BYTE, l.c); o.generateMipmap(o.TEXTURE_2D); ultima = l.n
  }
  const programma = (fs: string) => {
    if (pronti.has(fs)) return pronti.get(fs)!
    const g = gl!, p = g.createProgram()!
    for (const [k, x] of [[g.VERTEX_SHADER, '#version 300 es\nlayout(location=0) in vec2 p;void main(){gl_Position=vec4(p,0.,1.);}'], [g.FRAGMENT_SHADER, fs]] as [number, string][]) { const q = g.createShader(k)!; g.shaderSource(q, x); g.compileShader(q); if (!g.getShaderParameter(q, g.COMPILE_STATUS)) console.warn('stagioni: materia', g.getShaderInfoLog(q)); g.attachShader(p, q) }
    g.linkProgram(p); const x = g.getProgramParameter(p, g.LINK_STATUS) ? { p, u: new Map<string, WebGLUniformLocation | null>() } : null; pronti.set(fs, x); return x
  }
  return (g: G, v: Sguardo, w: number, F: number, fs: string, velo: Velo, num: { t: number; l: number; u: number }, lastra?: Lastra, brina?: Lastra | null): boolean => {
    if (persa) return false; if (!c) apri(); if (!c || !gl) return false
    const k = programma(fs); if (!k) return false
    const x0 = Math.max(0, v.x), y0 = Math.max(0, v.y), x1 = Math.min(w, v.x + v.w), y1 = Math.min(F, v.y + v.h); if (x1 <= x0 || y1 <= y0) return true
    const W = Math.ceil((x1 - x0) * v.k), H = Math.ceil((y1 - y0) * v.k); if (c.width !== W || c.height !== H) { c.width = W; c.height = H; gl.viewport(0, 0, W, H) }
    const o = gl, u = (n: string) => { if (!k.u.has(n)) k.u.set(n, o.getUniformLocation(k.p, n)); return k.u.get(n)! }
    gl.useProgram(k.p); gl.activeTexture(gl.TEXTURE0); gl.bindTexture(gl.TEXTURE_2D, mt); gl.texImage2D(gl.TEXTURE_2D, 0, gl.R8, velo.W, velo.H, 0, gl.RED, gl.UNSIGNED_BYTE, velo.punti()); gl.uniform1i(u('M'), 0)
    if (lastra) { gl.activeTexture(gl.TEXTURE1); gl.bindTexture(gl.TEXTURE_2D, st); if (lastra.n !== ultima) lastraSu(lastra); gl.uniform1i(u('S'), 1); gl.uniform4f(u('s'), lastra.x, lastra.y, lastra.w, lastra.h) }
    if (brina) { gl.activeTexture(gl.TEXTURE2); gl.bindTexture(gl.TEXTURE_2D, bt); if (brina.n !== ultimaB) { gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, brina.c); ultimaB = brina.n } gl.uniform1i(u('B'), 2) }
    gl.uniform2f(u('o'), x0, y0); gl.uniform4f(u('q'), v.parole.x0, v.parole.x1, v.tasti.sx, v.tasti.dx); for (const [n, x] of [['z', v.k], ['h', H], ['w', w], ['F', F], ['t', num.t], ['l', num.l], ['u', num.u]] as [string, number][]) gl.uniform1f(u(n), x)
    gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4); g.drawImage(c, x0, y0, W / v.k, H / v.k); return true
  }
})()

/** Una griglia larga 3 px a cella: quanto è appannato il ghiaccio, o quanto è bagnata la terra. In altezza segue il campo. */
export class Velo {
  readonly W: number; readonly H = 20; a: Float32Array; private b: Float32Array; private p: Uint8Array
  constructor(private w: number, pieno: number) { this.W = Math.ceil(w / 3); const n = this.W * this.H; this.a = new Float32Array(n).fill(pieno); this.b = new Float32Array(n); this.p = new Uint8Array(n) }
  punti() { for (let i = 0; i < this.a.length; i++) this.p[i] = this.a[i] * 255; return this.p }
  di(x: number, y: number, F: number) { return this.a[lim(y / F * this.H | 0, 0, this.H - 1) * this.W + lim(x / this.w * this.W | 0, 0, this.W - 1)] }
  riempi(meta: (x: number) => number) { for (let k = 0; k < this.a.length; k++) this.a[k] = meta((k % this.W + .5) * this.w / this.W) }
  /** Porta verso `a` le celle vicine a un punto, con un bordo morbido. */
  segna(x: number, y: number, F: number, l: number, a: number, forza: number) {
    const cx = this.w / this.W, cy = F / this.H
    for (let j = Math.max(0, (y - l) / cy | 0); j <= Math.min(this.H - 1, (y + l) / cy | 0); j++) for (let i = Math.max(0, (x - l) / cx | 0); i <= Math.min(this.W - 1, (x + l) / cx | 0); i++) {
      const d = Math.hypot((i + .5) * cx - x, (j + .5) * cy - y) / l; if (d < 1) { const k = j * this.W + i; this.a[k] += (a - this.a[k]) * forza * (1 - liscio(.45, 1, d)) }
    }
  }
  /** Il ghiaccio si riappanna dai bordi e da dove è già appannato; sotto le parole resta quasi pulito. */
  appanna(dt: number, meta: (x: number) => number) {
    const { a, b, W, H } = this, cx = this.w / W
    for (let i = 0; i < W; i++) { const m = meta((i + .5) * cx); for (let j = 0; j < H; j++) { const k = j * W + i, s = ((i ? a[k - 1] : 1) + (i < W - 1 ? a[k + 1] : 1) + (j ? a[k - W] : 1) + (j < H - 1 ? a[k + W] : 1)) / 4, q = a[k]; b[k] = q + (m - q) * Math.min(1, dt * (q > m ? 1.6 : .02 + .9 * s * s)) + (s - q) * Math.min(.5, dt * 1.6) } }
    this.a = b; this.b = a
  }
  /** L'acqua scende piano nella terra e si asciuga. */
  scende(dt: number) {
    const { a, b, W, H } = this
    for (let j = 0; j < H; j++) for (let i = 0; i < W; i++) { const k = j * W + i, su = j ? a[k - W] : 0, s = ((i ? a[k - 1] : a[k]) + (i < W - 1 ? a[k + 1] : a[k])) / 2; b[k] = Math.max(0, (a[k] + (su - a[k]) * Math.min(1, dt * 1.5) + (s - a[k]) * Math.min(.5, dt * .9)) * (1 - dt * .085)) }
    this.a = b; this.b = a
  }
}

let conto = 0
/** Il disegno fermo di un materiale nella parte in vista, rifatto solo se cambiano vista, risoluzione o misura del campo. */
const tieni = (f: (g: G) => void) => {
  let l: Lastra | null = null, chiave = ''
  return (v: Sguardo, W: number, H: number): Lastra | null => {
    const x = Math.max(0, v.x), y = Math.max(0, v.y), w = Math.min(W, v.x + v.w) - x, h = Math.min(H, v.y + v.h) - y; if (w <= 0 || h <= 0) return null
    const n = [x, y, w, h, v.k, W, H].map(a => a.toFixed(1)).join()
    if (n !== chiave || !l) { l = { c: tela(w, h, v.k, g => { g.translate(-x, -y); f(g) }), x, y, w, h, n: ++conto }; chiave = n }
    return l
  }
}
const dentro = (g: G, m: Mondo, f: () => void) => { g.save(); g.beginPath(); g.roundRect(0, 0, m.w, m.F, m.R); g.clip(); f(); g.restore() }
/** Senza scheda grafica il ghiaccio non si scurisce da sé: un velo di notte sotto le parole e i tasti. */
const ombra = (g: G, m: Mondo, v: Sguardo) => { const o = g.createLinearGradient(0, 0, m.w, 0); for (let i = 0; i <= 60; i++) o.addColorStop(i / 60, `rgba(6,14,24,${(.94 * zitto(v, i / 60 * m.w)).toFixed(3)})`); g.fillStyle = o; g.fillRect(0, 0, m.w, m.F) }
/** Il filo del campo, nel colore del materiale: sopra lo copre la scena. */
const filo = (g: G, m: Mondo, c: string) => { const { w, F, R } = m; g.strokeStyle = c; g.lineWidth = 2; g.beginPath(); g.moveTo(1, R); g.lineTo(1, F - R); g.arcTo(1, F - 1, R, F - 1, R - 1); g.lineTo(w - R, F - 1); g.arcTo(w - 1, F - 1, w - 1, F - R, R - 1); g.lineTo(w - 1, R); g.stroke() }
/** Il mouse salta da un punto all'altro: si riempie la strada in mezzo. */
const strada = (o: { x: number; y: number; t: number }, x: number, y: number, f: (x: number, y: number) => void) => {
  const ora = performance.now(), d = Math.hypot(x - o.x, y - o.y), n = ora - o.t < 420 && d < 260 ? Math.max(1, Math.ceil(d / 4)) : 1
  for (let i = 1; i <= n; i++) { const k = i / n; f(n > 1 ? o.x + (x - o.x) * k : x, n > 1 ? o.y + (y - o.y) * k : y) } o.x = x; o.y = y; o.t = ora
}
const ACERO = typeof Path2D === 'undefined' ? null! : new Path2D('m-90 2030 45-863a95 95 0 0 0-111-98l-859 151 116-320a65 65 0 0 0-20-73l-941-762 212-99a65 65 0 0 0 34-79l-186-572 542 115a65 65 0 0 0 73-38l105-247 423 454a65 65 0 0 0 111-57l-204-1052 327 189a65 65 0 0 0 91-27l332-652 332 652a65 65 0 0 0 91 27l327-189-204 1052a65 65 0 0 0 111 57l423-454 105 247a65 65 0 0 0 73 38l542-115-186 572a65 65 0 0 0 34 79l212 99-941 762a65 65 0 0 0-20 73l116 320-859-151a95 95 0 0 0-111 98l45 863z')

/* ------------------------------------------------------------------ inverno */

export function ghiaccio(m: Mondo): Materia {
  const { w } = m, r = caso(71), velo = new Velo(w, 1), casa = w * .755, topo = { x: 0, y: 0, t: 0 }
  let gocce: { x: number; y: number; v: number; l: number; f: number }[] = [], fiato = 1e4, sguardo: Sguardo | null = null
  const lastra = tieni(g => {
    const r = caso(72), F = m.F
    g.fillStyle = verticale(g, 0, F, '#346080', '#1a405c', '#0c263e', '#071627'); g.fillRect(0, 0, w, F)
    for (let i = 0; i < w / 15; i++) alone(g, r() * w, r() * F, tra(r, 14, 62), r() < .52 ? '118,196,226' : '2,9,20', tra(r, .10, .30))
    const segno = (p: number[][], largo: number, c: string) => { g.strokeStyle = c; g.lineWidth = largo; g.beginPath(); for (const [x, y] of p) g.lineTo(x, y); g.stroke() }
    g.lineJoin = 'round'; g.lineCap = 'round'
    // Le bolle del fondo, salite d'inverno e fermate una sopra l'altra.
    const bolla = (x: number, y: number, a: number, o = 1) => {
      const b = a * .36, s = g.createLinearGradient(0, y - b, 0, y + b); s.addColorStop(0, `rgba(255,255,255,${.86 * o})`); s.addColorStop(.38, `rgba(190,226,246,${.24 * o})`); s.addColorStop(1, `rgba(214,240,252,${.58 * o})`)
      g.fillStyle = s; cerchio(g, x, y, a, b); g.strokeStyle = `rgba(255,255,255,${.5 * o})`; g.lineWidth = .22; g.beginPath(); g.ellipse(x, y, a, b, 0, 0, 7); g.stroke(); g.fillStyle = `rgba(255,255,255,${.95 * o})`; cerchio(g, x - a * .42, y - b * .38, a * .16, b * .2)
    }
    const pila = (x: number, y: number, n: number, a: number) => { for (let i = 0; i < n; i++) { const q = a * (1 - i * .1) * tra(r, .72, 1.12); if (y < F - 2) bolla(x + tra(r, -1.1, 1.1), y, q, tra(r, .55, 1)); y += q * .62 + tra(r, 1.5, 3) } }
    // Le spaccature: una lama chiara, e il velo che scende dietro.
    for (let x = -10; x < w + 20; x += tra(r, w / 17, w / 9)) {
      const p: number[][] = [], dx = tra(r, -46, 46), largo = tra(r, 12, 38) * (r() < .5 ? -1 : 1), forza = tra(r, .55, 1.15), y0 = r() < .7 ? -2 : F * tra(r, .1, .4), y1 = r() < .7 ? F + 2 : F * tra(r, .65, .9)
      for (let i = 0; i <= 8; i++) p.push([x + dx * i / 8 + tra(r, -4.5, 4.5) * (i ? 1 : 0), y0 + (y1 - y0) * i / 8])
      for (let j = 1; j <= 9; j++) { const u = (j / 9) ** 1.5; g.fillStyle = `rgba(166,216,243,${.075 * forza})`; g.beginPath(); for (const [a, b] of p) g.lineTo(a, b); for (const [a, b] of [...p].reverse()) g.lineTo(a + largo * u, b + 5 * u); g.fill() }
      segno(p, 2.6, `rgba(186,226,248,${.09 * forza})`); segno(p, 1.3, `rgba(206,236,252,${.30 * forza})`); segno(p, .6, `rgba(244,252,255,${.95 * forza})`)
      for (const [a, b] of p.slice(1, -1)) if (r() < .72) for (let n = 1 + (r() * 2 | 0); n--;) {
        let X = a, Y = b, an = (r() < .5 ? 0 : Math.PI) + tra(r, -.75, .75); const q = [[X, Y]], l = tra(r, 7, 34); for (let i = 0; i < l; i += 4) { an += tra(r, -.3, .3); X += Math.cos(an) * 4; Y += Math.sin(an) * 4; q.push([X, Y]) }
        segno(q, 1, `rgba(196,232,250,${.08 * forza})`); segno(q, .32, `rgba(230,246,255,${.46 * forza})`); if (r() < .5) { const [c, d] = q[q.length >> 1], e = an + tra(r, .5, 1.1); segno([[c, d], [c + Math.cos(e) * 7, d + Math.sin(e) * 7]], .24, `rgba(230,246,255,${.36 * forza})`) }
      }
    }
    for (let i = 0; i < w / 120; i++) { let X = r() * w, Y = tra(r, F * .25, F * .88); const q = [[X, Y]]; for (let n = 6 + r() * 14 | 0; n--;) { X += 9; Y += tra(r, -1.8, 1.8); q.push([X, Y]) } segno(q, 2.4, 'rgba(180,222,245,.06)'); segno(q, .36, 'rgba(226,244,255,.34)') }
    for (const u of [.045, .115, .2, .262, .305, .372, .418, .462, .505, .585, .628, .668, .712, .79, .838, .9, .955]) if (r() < .86) pila(u * w + tra(r, -8, 8), tra(r, F * .2, F * .5), 2 + r() * 4 | 0, tra(r, 2.2, 5.6))
    for (let i = 0; i < w * .55; i++) { g.fillStyle = `rgba(236,248,255,${tra(r, .16, .7)})`; const x = r() * w, y = tra(r, F * .12, F), a = r() ** 3 * .8 + .16; cerchio(g, x, y, a, a * .8) }
    for (let i = 0; i < w / 60; i++) { const x = r() * w, n = 4 + r() * 7 | 0; let y = F - tra(r, 0, 6); g.fillStyle = 'rgba(232,247,255,.6)'; for (let j = 0; j < n; j++) { cerchio(g, x + Math.sin(j * 1.3) * .8, y, .32 + j * .06, .28 + j * .05); y -= 2.1 + j * .25 } }
    // Una foglia d'acero dell'autunno, rimasta nel ghiaccio, e un pesce dell'estate che dorme sotto.
    g.save(); g.translate(w * .545, F * .54); g.rotate(.5); g.scale(.0062, .0062); g.fillStyle = 'rgba(4,14,28,.5)'; g.translate(260, 420); g.fill(ACERO); g.translate(-260, -420); const s = g.createLinearGradient(-1800, -1800, 1500, 1800); s.addColorStop(0, '#e8803f'); s.addColorStop(.5, '#c24a2b'); s.addColorStop(1, '#6d2028'); g.fillStyle = s; g.fill(ACERO)
    g.strokeStyle = 'rgba(70,14,10,.6)'; g.lineWidth = 60; for (const [x, y] of [[0, -1900], [-1500, -750], [1500, -750], [-900, 800], [900, 800]]) linea(g, 0, 1150, x, y); g.fillStyle = 'rgba(190,228,248,.20)'; g.fill(ACERO); g.restore(); bolla(w * .545 + 6.5, F * .54 - 6.2, 1.5); bolla(w * .545 - 5, F * .54 + 6.4, 1.1)
    g.save(); g.translate(w * .345, F * .74); g.fillStyle = 'rgba(150,206,226,.5)'; g.beginPath(); g.moveTo(6, 0); g.quadraticCurveTo(1.5, -3.2, -4, 0); g.quadraticCurveTo(1.5, 3.2, 6, 0); g.moveTo(-3, 0); g.lineTo(-7, -2.3); g.quadraticCurveTo(-5.6, 0, -7, 2.3); g.fill(); g.strokeStyle = 'rgba(8,30,46,.75)'; g.lineWidth = .3; g.beginPath(); g.arc(3.5, -.6, .55, .3, 2.8); g.stroke(); g.restore()
  })
  // La brina: felci che nascono dai bordi. Nel rosso quanto coprono, nel verde quando nascono: così, riappannandosi, ricrescono dalla radice alla punta.
  // I tratti uguali stanno in una figura sola, tenuta finché il campo non cambia altezza: a ogni ingrandimento si ricalca, non si rifà.
  let alte = -1, tratti = new Map<string, Path2D>()
  const LARGHI = [.95, .5, .26, 3.4, 1.5]
  const felci = (F: number) => {
    const r = caso(73); alte = F; tratti = new Map()
    const segna = (k: number, o: number, t: number, a: number, b: number, c: number, d: number) => { const n = `${k} ${Math.ceil(o * 8)} ${Math.round(t * 12)}`; let p = tratti.get(n); if (!p) tratti.set(n, p = new Path2D()); p.moveTo(a, b); p.lineTo(c, d) }
    const ramo = (x: number, y: number, a: number, l: number, k: number, nata: number, piega: number) => {
      const passo = [1.7, 1.25, .9][k], n = Math.max(2, Math.round(l / passo)), forza = [1, .84, .62][k]
      for (let i = 0; i < n; i++) {
        const u = i / n, x0 = x, y0 = y, o = forza * (1 - .42 * u), t = Math.min(1, nata + (1 - nata) * u * (k ? .55 : 1)); a += piega + (r() - .5) * [.08, .05, 0][k]; x += Math.cos(a) * passo; y += Math.sin(a) * passo
        segna(k, o, t, x0, y0, x, y); if (k < 2) segna(3 + k, [.22, .30][k] * (1 - .6 * u), t, x0, y0, x, y)
        if (k < 2 && i > 0) for (const v of [-1, 1]) { const q = l * (k ? .30 : .40) * (1 - u) ** .85 * tra(r, .72, 1.12); if (q > (k ? .9 : 1.5)) ramo(x, y, a + v * tra(r, .88, 1.08), q, k + 1, t, k ? 0 : -v * tra(r, .02, .07)) }
      }
    }
    for (let x = -6; x < w + 10; x += tra(r, 15, 30)) ramo(x, r() < .5 ? 5 : 8, Math.PI / 2 + tra(r, -.75, .75), tra(r, 16, 42), 0, 0, tra(r, -.045, .045))
    for (let x = -6; x < w + 10; x += tra(r, 12, 25)) ramo(x, F + 1, -Math.PI / 2 + tra(r, -.8, .8), tra(r, 18, 48), 0, 0, tra(r, -.045, .045))
    for (let i = 0; i < w / 60; i++) { const x = r() * w, y = tra(r, F * .3, F * .75), a = r() * 1.05, l = tra(r, 4, 9); for (let k = 0; k < 6; k++) ramo(x, y, a + k * Math.PI / 3, l, 1, .55, 0) }
  }
  const brina = tieni(g => {
    if (alte !== m.F) felci(m.F); g.fillStyle = '#000'; g.fillRect(0, 0, w, m.F); g.lineCap = 'round'; g.lineJoin = 'round'; g.globalCompositeOperation = 'lighten'
    for (const [n, p] of tratti) { const [k, o, t] = n.split(' ').map(Number); g.lineWidth = LARGHI[k]; g.strokeStyle = `rgb(${255 * o / 8 | 0},${255 * o / 8 * t / 12 | 0},0)`; g.stroke(p) }
  })
  const meta = (x: number) => Math.max(.05, 1 - .72 * (sguardo ? zitto(sguardo, x) : 0) - .74 * dosso(x, casa, 52))
  return {
    dopo: 10,
    passo(dt, _t, v) {
      if (!sguardo && v) { sguardo = v; velo.riempi(meta) } sguardo = v; const F = m.F; velo.appanna(dt, meta)
      if (fiato < w + 160) { fiato += dt * 760; for (let y = 4; y < F; y += 9) velo.segna(fiato, y, F, 46, 1, .8) }
      gocce = gocce.filter(g => g.y < F + 3 && g.l > 0)
      for (const g of gocce) { g.f -= dt; if (g.f <= 0) { g.v = g.v > 6 ? 1.5 : tra(r, 16, 34); g.f = tra(r, .12, .5) } g.y += g.v * dt; g.x += Math.sin(g.y * .5) * 1.2 * dt; g.l -= dt * .16; velo.segna(g.x, g.y - 1.5, F, 3.4, .04, .7) }
    },
    sotto(g, t, v) {
      const F = m.F; dentro(g, m, () => {
        const l = lastra(v, w, F); if (!l) return
        if (!scheda(g, v, w, F, GHIACCIO, velo, { t, l: casa, u: .93 + .07 * Math.sin(t * 5.3) * Math.sin(t * 2.1) }, l, brina(v, w, F))) { g.drawImage(l.c, l.x, l.y, l.w, l.h); ombra(g, m, v) }
        for (const q of gocce) { const o = Math.min(1, q.l * 2) * (1 - .8 * zitto(v, q.x)); g.fillStyle = `rgba(196,228,246,${.55 * o})`; cerchio(g, q.x, q.y, 1.15, 1.55); g.fillStyle = `rgba(8,26,42,${.55 * o})`; cerchio(g, q.x + .15, q.y + .35, .72, .9); g.fillStyle = `rgba(255,255,255,${.95 * o})`; cerchio(g, q.x - .38, q.y - .6, .34, .4) }
      }); filo(g, m, 'rgba(150,196,228,.5)')
    },
    sopra() {},
    tocca(x, y) {
      const F = m.F; if (y < -4 || y > F + 6 || x < -6 || x > w + 6) { topo.t = 0; return }
      strada(topo, x, y, (a, b) => { velo.segna(a, b, F, 21, 0, .70); if (gocce.length < 26 && r() < .035 && b < F - 14) gocce.push({ x: a + tra(r, -7, 7), y: b + tra(r, 7, 12), v: 0, l: tra(r, .7, 1.2), f: tra(r, .1, .7) }) })
    },
    tasto(x) { velo.segna(x, m.F / 2, m.F, 20, .1, .5) },
    soffio() { fiato = -60 },
  }
}

/* ---------------------------------------------------------------- primavera */

type Ramo = { p: number[]; da: number; l: number; lato: number }
type Pianta = { x: number; h: number }
export function terra(m: Mondo, piante: Pianta[]): Materia {
  const { w } = m, r = caso(81), velo = new Velo(w, 0), topo = { x: -99, y: -99, t: 0 }, tx = w * .462, e = lim(w / 736, .72, 1.1)
  let gocce: { x: number; y: number; v: number; l: number }[] = [], germogli: { x: number; e: number; v: number; vita: number; h: number; a: number; c: number; y: number }[] = [], vicino = 0, largo = 20
  // Le radici: una maestra per pianta, con i rami. `f` dice quanta se ne vede: cresce con l'acqua, torna indietro all'asciutto.
  const radici = piante.map(p => {
    const lungo = lim(20 + p.h * .72, 22, 54) * tra(r, .85, 1.12), rami: Ramo[] = []
    const cresci = (x: number, y: number, a: number, l: number, da: number, k: number) => {
      const pt = [x, y]; const passi = Math.max(3, l / 2.1 | 0)
      for (let i = 0; i < passi; i++) { a += tra(r, -.26, .26) + (Math.PI / 2 - a) * (k ? .045 : .1); x += Math.cos(a) * 2.1; y += Math.sin(a) * 2.1; pt.push(x, y); const f = i / passi; if (k < 2 && i > 1 && r() < (k ? .22 : .46)) cresci(x, y, a + (r() < .5 ? -1 : 1) * tra(r, .55, 1.15), l * (1 - f) * tra(r, .42, .8), da + (1 - da) * f * .9, k + 1) }
      rami.push({ p: pt, da, l: pt.length / 2 - 1, lato: k })
    }
    for (let i = p.h > 40 ? 3 : 2; i--;) cresci(p.x + tra(r, -1.2, 1.2), 1, Math.PI / 2 + tra(r, -.75, .75), lungo * (i ? tra(r, .5, .8) : 1), 0, i ? 1 : 0)
    return { x: p.x, rami, f: .42, vista: -1, chiave: '', c: null as HTMLCanvasElement | null }
  })
  const barba = Array.from({ length: Math.round(w / 3.4) }, () => [r() * w, tra(r, 4, 12), tra(r, -.5, .5), r()])
  let orlo = -1; const peluria = (v: Sguardo) => tieni(g => { g.strokeStyle = 'rgba(196,168,126,.4)'; g.lineWidth = .3; g.lineCap = 'round'; for (const [x, l, a, k] of barba) { g.globalAlpha = 1 - .7 * zitto(v, x); g.beginPath(); g.moveTo(x, 0); g.quadraticCurveTo(x + a * 4, l * .5, x + a * 9 + k, l); g.stroke() } })
  let pelo: ReturnType<typeof tieni> | null = null
  // Ogni radice sta in una figura sua, rifatta solo mentre cresce o si ritira: disegnarle tutte a ogni fotogramma costava metà della fluidità.
  const LARGA = 50, SPESSI = [[1.7, 1.2, .75], [.95, .62], [.45]]
  const radice = (g: G, q: typeof radici[0], v: Sguardo) => {
    const F = m.F, d = Math.round(v.materia * 4) / 4, n = `${v.k.toFixed(2)} ${d} ${F}`
    if (Math.abs(q.f - q.vista) > .006 || n !== q.chiave || !q.c) {
      q.vista = q.f; q.chiave = n; const c = q.c ??= document.createElement('canvas'), W = Math.ceil(LARGA * 2 * v.k), H = Math.ceil(F * v.k); c.width = W; c.height = H
      const h = c.getContext('2d')!, tratti = SPESSI.map(a => a.map(() => new Path2D())), peli = new Path2D(); h.scale(v.k, v.k); h.translate(LARGA - q.x, 0); h.lineCap = 'round'; h.lineJoin = 'round'
      for (const { p, da, l, lato } of q.rami) {
        const n = lim((q.f - da) / (1.02 - da), 0, 1) * l; if (n < .3) continue
        const fine = Math.floor(n), k = SPESSI[lato].length
        for (let j = 0; j < k; j++) { const a = Math.floor(fine * j / k), b = Math.floor(fine * (j + 1) / k), t = tratti[lato][j]; t.moveTo(p[a * 2], p[a * 2 + 1]); for (let i = a + 1; i <= b; i++) t.lineTo(p[i * 2], p[i * 2 + 1]); if (j === k - 1 && fine < l) t.lineTo(p[fine * 2] + (p[fine * 2 + 2] - p[fine * 2]) * (n - fine), p[fine * 2 + 1] + (p[fine * 2 + 3] - p[fine * 2 + 1]) * (n - fine)) }
        // Da vicino, i peli assorbenti in punta.
        if (d) for (let i = Math.max(1, fine - 7); i < fine; i++) for (const s of [-1, 1]) { const x = p[i * 2], y = p[i * 2 + 1], X = p[i * 2 + 2], Y = p[i * 2 + 3], a = Math.atan2(Y - y, X - x) + s * 1.35; for (const u of [0, .5]) { const A = x + (X - x) * u, B = y + (Y - y) * u; peli.moveTo(A, B); peli.lineTo(A + Math.cos(a) * 1.5, B + Math.sin(a) * 1.5) } }
      }
      for (const [c, z, dx, dy] of [['rgba(18,9,4,.62)', 1.5, .5, .5], ['#a9855d', 1, 0, 0], ['rgba(236,212,170,.72)', .42, -.22, 0]] as [string, number, number, number][]) { h.save(); h.translate(dx, dy); h.strokeStyle = c; tratti.forEach((a, k) => a.forEach((t, j) => { if (z > .5 || k < 2) { h.lineWidth = Math.max(.15, SPESSI[k][j] * z); h.stroke(t) } })); h.restore() }
      if (d) { h.globalAlpha = d; h.strokeStyle = 'rgba(244,226,190,.7)'; h.lineWidth = .09; h.stroke(peli) }
    }
    g.globalAlpha = 1 - .72 * zitto(v, q.x); g.drawImage(q.c, q.x - LARGA, 0, q.c.width / v.k, q.c.height / v.k); g.globalAlpha = 1
  }
  // La tana: una talpa dorme al lume di candela. L'ambra è solo dove c'è qualcuno.
  const roba = foglio(6, 10, 26, 20), guscio = foglio(7, 7, 14, 14), bulbo = foglio(6, 10, 12, 15)
  const tana = (g: G, t: number, v: Sguardo, o: number) => {
    const F = m.F, cy = F * .54, fi = .92 + .08 * Math.sin(t * 7.1) * Math.sin(t * 2.7)
    g.save(); g.globalAlpha = o; g.translate(tx, cy); g.scale(e, e); g.lineCap = 'round'
    const cunicolo = () => { g.beginPath(); g.moveTo(-12, -2); g.bezierCurveTo(-26, -4, -23, -17, -33, -20); g.quadraticCurveTo(-39, -22, -40, -cy / e - 2) }
    g.strokeStyle = 'rgba(8,4,2,.75)'; g.lineWidth = 8.4; cunicolo(); g.stroke(); const s0 = g.createLinearGradient(-10, 0, -38, -20); s0.addColorStop(0, '#8a4a1c'); s0.addColorStop(.45, '#2f180b'); s0.addColorStop(1, '#140a05'); g.strokeStyle = s0; g.lineWidth = 6.2; cunicolo(); g.stroke()
    const stanza = () => { g.beginPath(); g.moveTo(-18.5, 5); g.bezierCurveTo(-21, -5, -12, -12.5, 0, -12.8); g.bezierCurveTo(12, -13, 21, -5, 19, 4.5); g.quadraticCurveTo(18, 9.6, 10, 9.8); g.quadraticCurveTo(0, 10.6, -11, 9.8); g.quadraticCurveTo(-17.5, 9.4, -18.5, 5); g.closePath() }
    g.fillStyle = 'rgba(8,4,2,.8)'; g.save(); g.scale(1.07, 1.1); stanza(); g.fill(); g.restore(); const s = g.createRadialGradient(10, -3.4, .5, 6, -2, 25); s.addColorStop(0, '#fff0c4'); s.addColorStop(.14, '#ffcf7c'); s.addColorStop(.42, '#d98a36'); s.addColorStop(.75, '#7d431a'); s.addColorStop(1, '#3c1d0b'); g.fillStyle = s; stanza(); g.fill()
    g.save(); stanza(); g.clip()
    g.strokeStyle = 'rgba(70,34,12,.75)'; g.lineWidth = .5; for (const [x, l, b] of [[-11, 4.4, 1], [-6, 3, -.8], [-1.5, 5.4, .8], [5, 3.4, -1], [13, 4.4, -1.4]]) { g.beginPath(); g.moveTo(x, -14); g.quadraticCurveTo(x + b, -11, x + b * .4, -12.6 + l); g.stroke() }
    g.fillStyle = 'rgba(84,42,16,.85)'; g.beginPath(); g.moveTo(-20, 7); g.quadraticCurveTo(0, 5.8, 20, 7); g.lineTo(20, 12); g.lineTo(-20, 12); g.fill()
    // Il letto, la coperta e chi ci dorme.
    const f = 1 + .05 * Math.sin(t * 1.5); g.fillStyle = '#5b3216'; g.beginPath(); g.roundRect(-16.6, -1.4, 1.5, 9, .6); g.roundRect(1.6, 1.8, 1.4, 5.8, .6); g.roundRect(-16, 4.4, 18.4, 1.8, .6); g.fill()
    g.fillStyle = '#f3e7cf'; g.beginPath(); g.roundRect(-15.2, .6, 7, 4, 1.8); g.fill(); g.fillStyle = '#2f2830'; cerchio(g, -10.2, .8, 3.5, 2.8, -.12); g.fillStyle = '#e59a8c'; g.beginPath(); g.moveTo(-12.6, -1); g.quadraticCurveTo(-15.6, -1.6, -15.9, -.4); g.quadraticCurveTo(-15.2, .9, -12.4, .9); g.fill(); g.fillStyle = '#c96f66'; cerchio(g, -15.7, -.5, .62)
    g.strokeStyle = '#0f0a0c'; g.lineWidth = .32; if (vicino > .5) { g.fillStyle = '#fff6e0'; cerchio(g, -11.4, -.5, .62); g.fillStyle = '#0f0a0c'; cerchio(g, -11.55, -.5, .34) } else { g.beginPath(); g.arc(-11.4, -.7, .6, .3, 2.8); g.stroke() }
    g.fillStyle = '#b5412c'; g.beginPath(); g.moveTo(-8.8, 4.8); g.bezierCurveTo(-9.4, .6 - f, -6, -1.4 * f, -2.8, -1.2 * f); g.bezierCurveTo(.8, -1 * f, 1.8, 1.4, 1.9, 4.8); g.closePath(); g.fill(); g.strokeStyle = 'rgba(255,214,150,.5)'; g.lineWidth = .4; for (const x of [-6.4, -3.6, -.8]) { g.beginPath(); g.moveTo(x, 4.8); g.quadraticCurveTo(x - .3, 1, x + .6, -1); g.stroke() } g.fillStyle = '#ffe3ae'; g.beginPath(); g.moveTo(-9, 3.4); g.quadraticCurveTo(-8.8, -.4, -6.4, -1.1 * f); g.quadraticCurveTo(-7.4, .8, -7.6, 3.8); g.fill(); g.fillStyle = '#e59a8c'; cerchio(g, -7.6, 1.2, 1.1, .7, .6)
    // Il fungo che fa da tavolino, con la candela.
    g.fillStyle = '#efe0c4'; g.beginPath(); g.moveTo(9, 7.4); g.quadraticCurveTo(9.6, 4, 9.2, 2.2); g.lineTo(12.2, 2.2); g.quadraticCurveTo(11.9, 4, 12.6, 7.4); g.fill(); g.fillStyle = '#c4452e'; g.beginPath(); g.moveTo(5.8, 2.9); g.quadraticCurveTo(6.6, .4, 10.7, .4); g.quadraticCurveTo(14.8, .4, 15.6, 2.9); g.quadraticCurveTo(10.7, 4.1, 5.8, 2.9); g.fill(); g.fillStyle = '#fff3df'; for (const [x, y] of [[7.6, 2], [10.4, 2.7], [13.6, 1.9]]) cerchio(g, x, y, .5, .34)
    g.fillStyle = '#fff6e2'; g.beginPath(); g.roundRect(9.9, -3, 1.7, 3.6, .4); g.fill(); alone(g, 10.7, -4.6, 9, '255,214,130', .8 * fi); g.fillStyle = '#fffdf0'; g.beginPath(); g.moveTo(10.7, -7.2 * fi - .2); g.quadraticCurveTo(12.1, -4.4, 10.7, -3.3); g.quadraticCurveTo(9.3, -4.4, 10.7, -7.2 * fi - .2); g.fill()
    // Un quadretto, i libri, le pantofole, la vanga.
    roba(g, v.materia, 0, FERMA, g => {
      g.fillStyle = '#4a2610'; g.fillRect(-4.6, -8.8, 5, 4); g.fillStyle = '#f3e3bd'; g.fillRect(-4.1, -8.3, 4, 3); g.fillStyle = '#5d9a58'; g.beginPath(); g.moveTo(-4.1, -5.3); g.quadraticCurveTo(-2.6, -7.2, -.1, -5.9); g.lineTo(-.1, -5.3); g.fill(); g.fillStyle = '#ffb23f'; cerchio(g, -1.2, -7.4, .42)
      for (const [i, c] of ['#3d6b86', '#b8863a', '#7a3a4a'].entries()) { g.fillStyle = c; g.fillRect(5.2 + i * .25, 7 - i * .8, 3.1 - i * .4, .7) } g.fillStyle = '#c96f66'; cerchio(g, -3.4, 7.4, .9, .42); cerchio(g, -1.3, 7.6, .9, .42); g.fillStyle = '#fff'; cerchio(g, -2.9, 7.2, .26, .18); cerchio(g, -.8, 7.4, .26, .18)
      g.strokeStyle = '#6b4423'; g.lineWidth = .6; linea(g, 17.2, 6.4, 15.6, -3.4); g.fillStyle = '#9aa3ad'; g.beginPath(); g.moveTo(16.4, 5.6); g.lineTo(18.3, 5.3); g.quadraticCurveTo(18.6, 8, 17.6, 8.4); g.quadraticCurveTo(16.6, 8, 16.4, 5.6); g.fill()
    })
    g.restore(); g.restore()
  }
  // Il lombrico va e viene nella sua galleria, e si ritira se il mouse gli arriva vicino.
  const via = (u: number) => [w * (.575 + .115 * u), m.F * (.70 + .11 * Math.sin(u * 7.2 + 1) + .05 * Math.sin(u * 15))] as const
  const lombrico = { u: .55, v: .02, l: .30 }
  const formiche = Array.from({ length: 9 }, (_, i) => [i / 9, r()]), galleria = [[.742, 0], [.747, .2], [.738, .38], [.752, .52], [.772, .60], [.784, .78], [.768, .86]] as const
  const passi = (u: number) => { const k = lim(u, 0, .999) * (galleria.length - 1), i = k | 0, f = k - i, a = galleria[i], b = galleria[i + 1]; return [w * (a[0] + (b[0] - a[0]) * f), m.F * (a[1] + (b[1] - a[1]) * f)] as const }
  const vivi = (g: G, t: number, v: Sguardo) => {
    const o1 = 1 - .85 * zitto(v, w * .63), o2 = 1 - .85 * zitto(v, w * .757); g.lineCap = 'round'; g.lineJoin = 'round'
    g.globalAlpha = o1; g.strokeStyle = 'rgba(10,5,3,.6)'; g.lineWidth = 5; g.beginPath(); for (let u = 0; u <= 1; u += .04) g.lineTo(...via(u)); g.stroke()
    const corpo = (da: number, a: number, c: string, l: number) => { g.strokeStyle = c; g.lineWidth = l; g.beginPath(); for (let i = 0; i <= 14; i++) { const [x, y] = via(da + (a - da) * i / 14); g.lineTo(x, y + Math.sin(i * .9 + t * 2) * .22) } g.stroke() }
    const { u, l } = lombrico, a = u - l / 2, b = u + l / 2; corpo(a, b, '#a35a4c', 3); corpo(a + .02, b - .02, '#d98673', 1.9); corpo(a + l * .62, a + l * .76, '#eba68f', 3); corpo(a + .03, b - .03, 'rgba(255,220,200,.45)', .5)
    if (v.materia > 0) { g.globalAlpha = o1 * v.materia; g.strokeStyle = 'rgba(110,46,38,.55)'; g.lineWidth = .14; for (let i = 1; i < 34; i++) { const q = a + (b - a) * i / 34, [x, y] = via(q), [x1, y1] = via(q + .004), n = Math.atan2(y1 - y, x1 - x) + 1.57; linea(g, x - Math.cos(n) * 1.3, y - Math.sin(n) * 1.3, x + Math.cos(n) * 1.3, y + Math.sin(n) * 1.3) } }
    // Un guscio di pietra e un bulbo che aspetta.
    const ax = w * .40, bx = w * .545; g.globalAlpha = 1 - .95 * zitto(v, ax)
    g.save(); g.translate(ax, m.F * .76); guscio(g, v.materia, 0, FERMA, g => { g.lineCap = 'round'; g.strokeStyle = '#cdb692'; g.lineWidth = 1; g.beginPath(); for (let a = 0; a < 15; a += .25) g.lineTo(Math.cos(a) * a * .29, Math.sin(a) * a * .27); g.stroke(); g.strokeStyle = 'rgba(70,44,26,.8)'; g.lineWidth = .2; for (let a = 5; a < 15; a += .5) linea(g, Math.cos(a) * (a * .29 - .5), Math.sin(a) * (a * .27 - .5), Math.cos(a) * (a * .29 + .5), Math.sin(a) * (a * .27 + .5)) }); g.restore()
    g.globalAlpha = 1 - .95 * zitto(v, bx)
    g.save(); g.translate(bx, m.F * .36); bulbo(g, v.materia, 0, FERMA, g => { g.fillStyle = '#c99a6a'; g.beginPath(); g.moveTo(0, -5); g.bezierCurveTo(1, -2.6, 4, -1.6, 3.6, 1.2); g.quadraticCurveTo(2.8, 3.4, 0, 3.4); g.quadraticCurveTo(-2.8, 3.4, -3.6, 1.2); g.bezierCurveTo(-4, -1.6, -1, -2.6, 0, -5); g.fill(); g.strokeStyle = 'rgba(110,64,32,.7)'; g.lineWidth = .22; for (const s of [-2, -1, 0, 1, 2]) { g.beginPath(); g.moveTo(0, -4.6); g.quadraticCurveTo(s * 1.5, -.6, s * .7, 3.2); g.stroke() } g.fillStyle = '#a9d867'; g.beginPath(); g.moveTo(-.7, -4.4); g.quadraticCurveTo(-.4, -7.6, .5, -8.4); g.quadraticCurveTo(.9, -6, .6, -4.4); g.fill() }); g.restore()
    if (!(v.grana > 0)) { g.globalAlpha = 1; return }
    // Da vicino, le formiche nelle loro gallerie, con le uova, e i semi.
    g.globalAlpha = o2 * v.grana; g.strokeStyle = 'rgba(9,5,3,.78)'; g.lineWidth = 3.2; g.beginPath(); for (let i = 0; i <= 40; i++) g.lineTo(...passi(i / 40)); g.stroke(); g.fillStyle = 'rgba(9,5,3,.82)'; for (const [x, y, p, q] of [[.752, .54, 7.5, 4.2], [.784, .76, 7, 4]]) cerchio(g, x * w, y * m.F, p, q)
    g.fillStyle = '#f0e4cc'; for (let i = 0; i < 7; i++) cerchio(g, w * .784 - 3.6 + i * 1.15, m.F * .76 + 1.8 + (i % 2) * .5, .72, .5, .3)
    g.fillStyle = '#c98a5e'; for (const [s, f] of formiche) { const q = Math.abs(((t * .035 + s) % 1) * 2 - 1), [x, y] = passi(q), z = Math.sin(t * 13 + f * 9) * .2; cerchio(g, x - .8, y + z * .4, .62, .46); cerchio(g, x, y, .36, .32); cerchio(g, x + .7, y - z * .3, .46, .4); if (v.materia > 0) { g.save(); g.globalAlpha = o2 * v.materia; g.strokeStyle = '#c98a5e'; g.lineWidth = .1; for (const k of [-1, 0, 1]) { linea(g, x + k * .25, y, x + k * .6 + z, y + .95); linea(g, x + k * .25, y, x + k * .6 - z, y - .9) } g.restore() } }
    for (let i = 0; i < 12; i++) { const x = (i * .618 % 1) * w, y = m.F * (.22 + (i * .377 % 1) * .55); g.globalAlpha = v.grana * (1 - .85 * zitto(v, x)); g.save(); g.translate(x, y); g.rotate(i * 1.7); g.fillStyle = i % 3 ? '#d7b98a' : '#3a2a22'; cerchio(g, 0, 0, 1.1, .6); g.strokeStyle = 'rgba(60,34,18,.7)'; g.lineWidth = .12; linea(g, -.9, 0, .9, 0); g.restore() }
    g.globalAlpha = 1
  }
  // Dove passa il mouse nascono crochi, tulipani e narcisi; dopo qualche secondo tornano sotto terra.
  const petalo = (g: G, a: number, l: number, s: number, c: string[]) => { g.save(); g.rotate(a); g.fillStyle = verticale(g, 0, -l, ...c); g.beginPath(); g.moveTo(0, .6); g.bezierCurveTo(-s * 1.25, -l * .3, -s, -l * .86, 0, -l); g.bezierCurveTo(s, -l * .86, s * 1.25, -l * .3, 0, .6); g.fill(); g.restore() }
  const FIORI: ((g: G, ap: number) => void)[] = [
    (g, ap) => { for (const k of [-1, 1]) petalo(g, k * (.12 + .52 * ap), 9.6, 2.7, ['#4a2f8f', '#7b58cf', '#a98cf0']); g.strokeStyle = '#ffb23f'; g.lineWidth = .8; g.lineCap = 'round'; if (ap > .4) for (const k of [-.5, 0, .5]) linea(g, 0, -2, k * 2.2 * ap, -8.6 * ap); for (const k of [-1, 1]) petalo(g, k * (.05 + .24 * ap), 9.8, 2.9, ['#6a47bd', '#9c7cec', '#d3c2ff']); petalo(g, 0, 8.8, 2.7, ['#7b58cf', '#b79cf6', '#e8deff']) },
    (g, ap) => { for (const k of [-1, 1]) petalo(g, k * (.10 + .30 * ap), 9.8, 3.2, ['#9b2145', '#d4476a', '#f08a9c']); petalo(g, 0, 10, 3.3, ['#8c1c3e', '#c23a5e', '#e8768c']); for (const k of [-1, 1]) petalo(g, k * (.04 + .15 * ap), 9.2, 2.9, ['#c03058', '#ee6b85', '#ffb7bf']) },
    (g, ap) => { g.save(); g.translate(0, -4.4); g.scale(1, .86); for (let i = 0; i < 6; i++) petalo(g, i * 1.047 + .3, 2.4 + 5 * ap, 2.1, ['#e9b52a', '#ffdf6b', '#fff3b0']); g.fillStyle = '#e8861f'; cerchio(g, 0, 0, 1.1 + 1.5 * ap); g.fillStyle = '#ffb23f'; cerchio(g, 0, -.25, .9 + 1.2 * ap); g.fillStyle = '#a3520f'; cerchio(g, 0, 0, .5 + .5 * ap); g.restore() },
  ]
  const nasce = (g: G, q: typeof germogli[0], v: Sguardo) => {
    const s = lim(q.e, 0, 1.12), x = q.x, y0 = q.y, su = (q.h + q.y) * s, ap = liscio(.62, 1.02, q.e); if (s < .02) return
    g.lineCap = 'round'; g.strokeStyle = '#e9dcbc'; g.lineWidth = .7; for (const k of [-1, .2, 1]) { g.beginPath(); g.moveTo(x, y0 + 2); g.quadraticCurveTo(x + k * 1.6, y0 + 5 * s, x + k * 3, y0 + 10 * s); g.stroke() } g.fillStyle = '#b98a55'; cerchio(g, x, y0 + 1, 2, 2.3)
    const px = x + q.a * su * .22, py = y0 - su, foglia = (k: number, l: number) => { g.fillStyle = verticale(g, y0, y0 - l, '#2f6b35', '#6fb04a', '#b7e07a'); g.beginPath(); g.moveTo(x - 1, y0); g.quadraticCurveTo(x + k * l * .22, y0 - l * .55, x + k * l * .42, y0 - l); g.quadraticCurveTo(x + k * l * .06, y0 - l * .5, x + 1, y0); g.fill() }
    foglia(-1, su * .72); foglia(1, su * .6)
    for (const [c, l, d] of [['#4f8f3c', 1.7, 0], ['#a7d86a', .7, -.3]] as [string, number, number][]) { g.strokeStyle = c; g.lineWidth = l; g.beginPath(); g.moveTo(x + d, y0); g.quadraticCurveTo(x - q.a * 2 + d, y0 - su * .5, px + d, py); g.stroke() }
    g.save(); g.translate(px, py); g.rotate(q.a * .35); const k = (.45 + .55 * liscio(.3, .95, s)) * e; g.scale(k, k); FIORI[q.c](g, ap); g.restore(); void v
  }
  return {
    dopo: 9,
    passo(dt, t) {
      const F = m.F; velo.scende(dt); vicino += ((Math.hypot(topo.x - tx, topo.y - F * .54) < 26 && performance.now() - topo.t < 2500 ? 1 : 0) - vicino) * Math.min(1, dt * 6)
      for (const q of radici) { let u = 0; for (const [x, y] of [[-7, .3], [0, .3], [7, .3], [-5, .6], [5, .6], [0, .8]]) u += velo.di(q.x + x, y * F, F); const a = .42 + .58 * lim(u / 1.9, 0, 1); q.f += (a - q.f) * Math.min(1, dt * (a > q.f ? 1.7 : .22)) }
      gocce = gocce.filter(g => g.l > 0 && g.y < F - 2); for (const g of gocce) { g.y += g.v * dt; g.x += Math.sin(g.y * .7 + g.x) * 3 * dt; g.l -= dt * .7; velo.segna(g.x, g.y, F, 4.5, .85, .4) }
      germogli = germogli.filter(g => !(g.vita < 0 && g.e < .02)); for (const g of germogli) { g.vita -= dt; const a = g.vita > 0 ? 1 : 0; g.v += ((a - g.e) * (a ? 46 : 5) - g.v * (a ? 8.6 : 5)) * dt; g.e += g.v * dt }
      const d = Math.hypot(via(lombrico.u)[0] - topo.x, via(lombrico.u)[1] - topo.y), fuga = d < 34 && performance.now() - topo.t < 400 ? (via(lombrico.u)[0] > topo.x ? 1 : -1) * .5 : 0
      lombrico.v += ((Math.sin(t * .21) * .035 + fuga) - lombrico.v) * Math.min(1, dt * 3); lombrico.u = lim(lombrico.u + lombrico.v * dt, .16, .84); lombrico.l = .27 + .035 * Math.sin(t * 2.3) + Math.min(.06, Math.abs(lombrico.v) * .1)
    },
    sotto(g, t, v) {
      const F = m.F, o = 1 - .9 * zitto(v, tx); dentro(g, m, () => {
        if (!scheda(g, v, w, F, TERRA, velo, { t, l: tx, u: (.9 + .1 * Math.sin(t * 7.1) * Math.sin(t * 2.7) + .3 * vicino) * o })) { g.fillStyle = verticale(g, 0, F, '#1c120c', '#3a2415', '#46291a'); g.fillRect(0, 0, w, F) }
        const fin = Math.round(v.parole.x1 / 12); if (fin !== orlo || !pelo) { orlo = fin; pelo = peluria(v) } const b = pelo(v, w, 14); if (b) g.drawImage(b.c, b.x, b.y, b.w, b.h)
        for (const q of radici) if (q.x > v.x - LARGA && q.x < v.x + v.w + LARGA) radice(g, q, v)
        vivi(g, t, v); tana(g, t, v, o)
        for (const q of gocce) { const k = Math.min(1, q.l * 2) * (1 - .85 * zitto(v, q.x)); g.fillStyle = `rgba(150,206,232,${.7 * k})`; cerchio(g, q.x, q.y, .9, 1.35); g.fillStyle = `rgba(255,255,255,${.9 * k})`; cerchio(g, q.x - .28, q.y - .45, .28, .36) }
      }); filo(g, m, 'rgba(146,104,66,.62)')
    },
    sopra(g, _t, v) { for (const q of germogli) nasce(g, q, v) },
    tocca(x, y) {
      const F = m.F; if (y < -10 || y > F + 6 || x < 0 || x > w) { topo.t = 0; return }
      strada(topo, x, y, (a, b) => {
        velo.segna(a, b, F, 16, 1, .5); if (gocce.length < 60 && r() < .16) gocce.push({ x: a + tra(r, -8, 8), y: b + tra(r, -2, 6), v: tra(r, 12, 34), l: tra(r, .6, 1.3) })
        if (a > m.R + 6 && a < w - m.R - 6 && germogli.length < 40 && !germogli.some(g => Math.abs(g.x - a) < largo)) { germogli.push({ x: a + tra(r, -2, 2), e: 0, v: 0, vita: tra(r, 5, 11), h: tra(r, 15, 38) * e, a: tra(r, -1.5, 1.5), c: r() * 3 | 0, y: tra(r, 2.5, 8) }); largo = tra(r, 11, 34) }
      })
      for (const g of germogli) if (Math.abs(g.x - x) < 12 && g.vita > 0) g.vita = Math.max(g.vita, 6)
    },
    tasto(x) { velo.segna(x, m.F * .8, m.F, 12, .8, .5) },
    soffio() { for (let x = m.R + 14; x < w - m.R; x += tra(r, 15, 34)) { velo.segna(x, 6, m.F, 20, 1, .9); gocce.push({ x, y: 4, v: tra(r, 26, 50), l: 1.4 }); if (!germogli.some(g => Math.abs(g.x - x) < 11)) germogli.push({ x, e: -.15 * r(), v: 0, vita: tra(r, 5, 11), h: tra(r, 15, 38) * e, a: tra(r, -1.5, 1.5), c: r() * 3 | 0, y: tra(r, 2.5, 8) }) } },
  }
}

/* ------------------------------------------------------------------ autunno */

const TINTE = ['#c8402b', '#dd5a2c', '#ee862b', '#f0a63c', '#8f2c2a', '#a5472a', '#d9ad4c', '#6e3524']
const FOGLIE: ((g: G) => void)[] = [
  g => { g.scale(.0056, .0056); g.fill(ACERO) },
  g => { g.beginPath(); g.moveTo(0, -10.5); g.bezierCurveTo(7, -5, 6, 5.5, .5, 9); g.lineTo(.5, 11.5); g.lineTo(-.5, 11.5); g.lineTo(-.5, 9); g.bezierCurveTo(-6, 5.5, -7, -5, 0, -10.5); g.fill() },
  g => { g.beginPath(); g.moveTo(0, -9.5); g.bezierCurveTo(3.5, -5, 10, 1, 7, 5.5); g.quadraticCurveTo(3, 8.5, .5, 7); g.lineTo(.5, 11.5); g.lineTo(-.5, 11.5); g.lineTo(-.5, 7); g.quadraticCurveTo(-3, 8.5, -7, 5.5); g.bezierCurveTo(-10, 1, -3.5, -5, 0, -9.5); g.fill() },
]
export function sottobosco(m: Mondo): Materia {
  const { w } = m, r = caso(91), vuoto = new Velo(w, 0), lanterna = w * .27, topo = { x: 0, y: 0, t: 0 }, gx = w * .565
  // Ogni foglia porta la sua ombra: si disegna una volta per misura, poi si copia.
  const BUI = 7, carte = FOGLIE.map((f, i) => TINTE.map(c => Array.from({ length: BUI }, (_, b) => figura(30, 30, (g, d) => {
    g.save(); g.translate(15, 15); g.shadowColor = 'rgba(6,2,1,.8)'; g.shadowBlur = 8; g.shadowOffsetX = 2; g.shadowOffsetY = 5; g.fillStyle = c; f(g); g.restore()
    const s = g.createLinearGradient(6, 5, 24, 25); s.addColorStop(0, 'rgba(255,226,158,.42)'); s.addColorStop(.5, 'rgba(255,190,110,0)'); s.addColorStop(1, 'rgba(40,8,2,.52)'); g.save(); g.globalCompositeOperation = 'source-atop'; g.save(); g.translate(15, 15); g.fillStyle = s; g.translate(-15, -15); g.fillRect(0, 0, 30, 30); g.restore()
    const nervi = i ? [[15, 6], [10, 11], [20, 11], [10, 16], [20, 16]] : [[15, 5], [6, 11], [24, 11], [9, 20], [21, 20]], oy = (y: number) => (i ? y + 4 : 20.5); g.strokeStyle = 'rgba(74,20,6,.5)'; g.lineWidth = .55; for (const [x, y] of nervi) linea(g, 15, oy(y), x, y); linea(g, 15, 6, 15, 25)
    if (d) { g.lineWidth = .2; g.strokeStyle = `rgba(74,20,6,${.6 * d})`; for (const [x, y] of nervi) { const y0 = oy(y), dx = x - 15, dy = y - y0, l = Math.hypot(dx, dy) || 1; for (let u = .25; u < .95; u += .14) for (const v of [-1, 1]) { const a = Math.atan2(dy, dx) + v * .85, q = l * .3 * (1.1 - u); linea(g, 15 + dx * u, y0 + dy * u, 15 + dx * u + Math.cos(a) * q, y0 + dy * u + Math.sin(a) * q) } } } if (b) { g.globalAlpha = 1; g.fillStyle = `rgba(13,7,5,${b / (BUI - 1) * .86})`; g.fillRect(0, 0, 30, 30) } g.restore()
  }))))
  type F = { x: number; y: number; hx: number; hy: number; s: number; c: number; d: number; a: number; ha: number; g: number; hg: number; vx: number; vy: number; w: number; via: number; buia: number }
  // Tre piani: dietro grandi e quasi nere, in mezzo in ombra, davanti le più vive. Verso il fondo si spengono, come la luce nell'acqua d'estate.
  const foglie: F[] = [], quota = (x: number) => .84 + .24 * dosso(x, w * .72, w * .20) - .22 * dosso(x, lanterna, w * .10)
  const metti = (n: number, da: number, a: number, buia: (y: number) => number, su: number, tinte: number[]) => { for (let i = 0; i < n; i++) { const x = tra(r, -4, w + 4), y = 1.02 - r() ** .9 * quota(x) * su, an = r() * 6.28, s = r() < .62 ? 0 : r() < .55 ? 1 : 2, g = tra(r, .62, 1); foglie.push({ x, y, hx: x, hy: y, s, c: scelto(r, tinte), d: tra(r, da, a), a: an, ha: an, g, hg: g, vx: 0, vy: 0, w: 0, via: 0, buia: buia(y) }) } }
  metti(w * .38 | 0, 23, 31, () => .74, 1.2, [0, 4, 5, 7]); metti(w * .52 | 0, 18, 25, y => .36 + .30 * y, 1.12, [0, 1, 4, 5, 6, 7]); metti(w * .40 | 0, 15, 21, y => .04 + .40 * y, 1.02, [0, 1, 2, 3, 5, 6])
  // Quello che si trova spostando le foglie: funghi, castagne, ghiande, una lumaca, e un ghiro che dorme.
  const porcino = (g: G, h: number, a: number) => {
    g.save(); g.rotate(a); g.fillStyle = verticale(g, -h * .8, 0, '#f7eeda', '#d9c39a', '#a98a5e'); g.beginPath(); g.moveTo(-h * .16, -h * .66); g.quadraticCurveTo(-h * .2, -h * .3, -h * .3, -h * .08); g.quadraticCurveTo(0, h * .1, h * .3, -h * .08); g.quadraticCurveTo(h * .2, -h * .3, h * .16, -h * .66); g.fill()
    g.fillStyle = '#e8d6a6'; cerchio(g, 0, -h * .62, h * .46, h * .12); g.fillStyle = verticale(g, -h * 1.1, -h * .55, '#c08a55', '#8b5730', '#5f3819'); g.beginPath(); g.moveTo(-h * .56, -h * .6); g.quadraticCurveTo(-h * .56, -h * 1.12, 0, -h * 1.14); g.quadraticCurveTo(h * .56, -h * 1.12, h * .56, -h * .6); g.quadraticCurveTo(0, -h * .74, -h * .56, -h * .6); g.fill(); g.fillStyle = 'rgba(255,226,180,.5)'; cerchio(g, -h * .2, -h * .96, h * .17, h * .07, -.3); g.restore()
  }
  const TESORI: [number, number, number, (g: G, t: number, v: Sguardo) => void][] = [
    [.405, .90, 1.15, g => { porcino(g, 17, -.08); g.translate(12, 1); porcino(g, 10, .16) }], [.475, .88, 1.5, (g, t, v) => Q.castagne(g, t, v)], [.655, .86, 1.5, (g, t, v) => Q.ghiande(g, t, v)],
    [.715, .90, 1.05, g => { porcino(g, 15, .12); g.translate(-11, 1); porcino(g, 9, -.2) }], [.775, .80, 1.7, (g, t, v) => Q.lumaca(g, t, v)], [.835, .88, 1.4, (g, t, v) => Q.castagne(g, t, v)],
  ]
  const ghiro = (g: G, t: number, v: Sguardo) => {
    const y = m.F * .66, f = 1 + .03 * Math.sin(t * 1.4), o = 1 - .9 * zitto(v, gx); g.save(); g.globalAlpha = o; g.translate(gx, y); alone(g, 0, 0, 24, '255,176,90', .16)
    g.fillStyle = '#2b2a14'; cerchio(g, 0, 4, 13, 6); for (let i = 0; i < 44; i++) { g.strokeStyle = i % 3 ? '#5f6a2c' : '#8a9440'; g.lineWidth = .5; const a = i / 44 * 6.28, x = Math.cos(a) * 12, q = 4 + Math.sin(a) * 5.2; linea(g, x, q, x * 1.12 + Math.sin(i * 2.3), q - 2.4 - (i % 4) * .4) }
    g.scale(f, f); g.fillStyle = '#8f6a4a'; cerchio(g, .5, 0, 8.6, 6.4); g.fillStyle = '#b08a62'; cerchio(g, -.6, -1.4, 7, 4.6, -.1); g.fillStyle = '#e9d3b0'; cerchio(g, -3.6, 1.6, 3.8, 2.7, .3)
    g.fillStyle = '#a57d57'; cerchio(g, -4.4, -.8, 3.7, 3.2, -.2); g.fillStyle = '#c99c78'; cerchio(g, -5, -3.9, 1.5, 1.4); cerchio(g, -1.9, -3.8, 1.4, 1.3); g.fillStyle = '#e8b6a0'; cerchio(g, -5, -3.8, .8, .75); g.strokeStyle = '#1b100b'; g.lineWidth = .5; for (const x of [-6, -3.3]) { g.beginPath(); g.arc(x, -.9, .85, .3, 2.8); g.stroke() } g.fillStyle = '#d77f76'; cerchio(g, -5.6, .9, .55, .42)
    g.strokeStyle = '#7a5839'; g.lineCap = 'round'; g.lineWidth = 4.6; g.beginPath(); g.moveTo(8.6, 1.4); g.bezierCurveTo(9, 7.2, 1, 7.4, -4.6, 5.4); g.stroke(); g.strokeStyle = '#a98560'; g.lineWidth = 2.4; g.beginPath(); g.moveTo(8.6, 1.2); g.bezierCurveTo(8.6, 6.4, 1, 6.6, -4.4, 4.9); g.stroke()
    if (v.materia > 0) { g.globalAlpha = o * v.materia; g.strokeStyle = 'rgba(236,206,168,.6)'; g.lineWidth = .13; for (let i = 0; i < 70; i++) { const a = i * 2.4, q = Math.sqrt(i / 70); linea(g, Math.cos(a) * 7.4 * q, Math.sin(a) * 5 * q - .6, Math.cos(a) * 7.4 * q + 1.2, Math.sin(a) * 5 * q - .1) } g.strokeStyle = 'rgba(40,24,16,.7)'; for (const s of [-1, 0, 1]) linea(g, -6, .8, -9.4, .5 + s * .9) } g.restore()
  }
  let raffica = 0, sguardo: Sguardo | null = null, alto = m.F
  return {
    dopo: 7,
    passo(dt, t, v) {
      sguardo = v; const H = m.F; raffica *= Math.exp(-dt * 1.4); if (H !== alto) { for (const f of foglie) f.y *= H / alto; alto = H }      // il campo cresce o si stringe: il letto di foglie con lui
      for (const f of foglie) {
        const q = v ? zitto(v, f.hx) : 0, hy = Math.min(H * .985, f.hy * H + q * (H * .97 - f.hy * H) * .9); f.via = Math.max(0, f.via - dt)
        if (f.via > 0) { f.vy += 90 * dt; f.vx += (Math.sin(t * 5 + f.ha) * 40 + raffica) * dt; f.vx *= 1 - 2.2 * dt; f.vy *= 1 - 2.4 * dt; f.a += f.w * dt; f.w *= 1 - .8 * dt; f.g = .3 + .7 * Math.abs(Math.cos(t * 4 + f.ha)); if (f.y > H - 2) { f.y = H - 2; f.vy *= -.15; f.vx *= .6; f.w *= .5 } if (f.y < -2) { f.y = -2; f.vy = Math.abs(f.vy) * .3 } }
        else { const k = 2.6; f.vx += ((f.hx - f.x) * k - f.vx * 3.1) * dt; f.vy += ((hy - f.y) * k - f.vy * 3.1) * dt; f.a += (f.ha - f.a) * Math.min(1, dt * 1.6); f.g += (f.hg - f.g) * Math.min(1, dt * 2) }
        f.x += f.vx * dt; f.y += f.vy * dt
      }
    },
    sotto(g, t, v) {
      const H = m.F, fi = .9 + .1 * Math.sin(t * 7) * Math.sin(t * 3.1); if (!sguardo) { sguardo = v; for (const f of foglie) { const q = zitto(v, f.hx); f.y = Math.min(H * .985, f.hy * H + q * (H * .97 - f.hy * H) * .9) } }
      dentro(g, m, () => {
        if (!scheda(g, v, w, H, SUOLO, vuoto, { t, l: lanterna, u: fi })) { g.fillStyle = verticale(g, 0, H, '#1a110c', '#0c0807'); g.fillRect(0, 0, w, H) }
        ghiro(g, t, v)
        for (const [u, y, z, f] of TESORI) { const x = u * w, o = 1 - .95 * zitto(v, x); if (o < .1) continue; g.save(); g.globalAlpha = o; g.translate(x, y * H); alone(g, 0, -4, 15, '255,186,104', .15); g.scale(z, z); f(g, t, v); g.restore() }
        const M = g.getTransform(); g.save()
        for (const f of foglie) {
          if (f.x < v.x - 20 || f.x > v.x + v.w + 20) continue
          const q = zitto(v, f.x), l = dosso(f.x, lanterna, 150), b = Math.min(.86, (f.via > 0 ? f.buia * .35 : f.buia * (1 - .5 * l)) + .30 * q), s = carte[f.s][f.c][Math.round(b / .86 * (BUI - 1))].di(v.k * f.d / 30, v.materia), c = Math.cos(f.a), n = Math.sin(f.a); g.setTransform(M.a * c * f.g, M.d * n * f.g, -M.a * n, M.d * c, M.a * f.x + M.e, M.d * f.y + M.f); g.globalAlpha = 1 - .55 * q; g.drawImage(s, -f.d / 2, -f.d / 2, f.d, f.d)
        }
        g.restore()
      }); g.strokeStyle = verticale(g, 0, H, 'rgba(158,98,52,.10)', 'rgba(158,98,52,.62)'); g.lineWidth = 2; g.beginPath(); g.roundRect(1, 1, w - 2, H - 2, m.R - 1); g.stroke()
    },
    sopra() {},
    tocca(x, y, vx, vy) {
      const H = m.F; if (y < -8 || y > H + 6 || x < -4 || x > w + 4) { topo.t = 0; return }
      strada(topo, x, y, (a, b) => { for (const f of foglie) { const dx = f.x - a, dy = f.y - b, d = Math.hypot(dx, dy); if (d < 23) { const p = 1 - d / 23, u = d || 1; f.via = tra(r, .55, 1.5); f.vx += (dx / u * 210 + vx * .16) * p * .5; f.vy += (dy / u * 130 - 60 + vy * .1) * p * .5; f.w = tra(r, -9, 9) } } })
    },
    tasto(x) { for (const f of foglie) if (Math.abs(f.x - x) < 16 && r() < .5) { f.via = tra(r, .3, .8); f.vy = -tra(r, 20, 60); f.vx = tra(r, 20, 90); f.w = tra(r, -6, 6) } },
    soffio() { raffica = 420; for (const f of foglie) if (r() < .7) { f.via = tra(r, .5, 1.7); f.vx = tra(r, 60, 280); f.vy = -tra(r, 20, 120); f.w = tra(r, -11, 11) } },
  }
}
