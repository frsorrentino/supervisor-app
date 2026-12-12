<script lang="ts">
  // Il QR nero su bianco, col margine di quattro moduli che le fotocamere vogliono; correzione L come il relay. Scaduto, sbiadito.
  import qrcode from 'qrcode-generator'
  let { text, dim = false, label }: { text: string; dim?: boolean; label: string } = $props()
  const cells = $derived.by(() => {
    const q = qrcode(0, 'L')
    q.addData(text, 'Byte')
    q.make()
    const n = q.getModuleCount()
    let d = ''
    for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) if (q.isDark(y, x)) d += `M${x + 4} ${y + 4}h1v1h-1z`
    return { n: n + 8, d }
  })
</script>

<svg class="qr" class:dim viewBox="0 0 {cells.n} {cells.n}" role="img" aria-label={label} shape-rendering="crispEdges"><rect width={cells.n} height={cells.n} fill="#fff" /><path d={cells.d} /></svg>

<style>
  .qr { width: 100%; height: auto; display: block; border-radius: 14px; }
  .qr path { fill: #000; }
  .qr.dim path { fill: #9a9a9a; }
</style>
