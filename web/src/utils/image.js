/**
 * 上传前的图片处理（纯浏览器端，与后端解耦）：
 * - 智能压缩：长边超过 1920px 才重绘，PNG 无 Alpha 通道转 JPEG（体积显著下降），有透明度则保留 PNG
 * - 水印：平铺斜向文字，真正写入像素
 * - GIF / SVG 跳过重绘，保留动画与矢量特性
 * 产出的 File 直接提交上传，因此服务端拿到的是「最终大小」，前后端统计一致。
 */

const MAX_EDGE = 1920
const RESIZE_THRESHOLD = 500 * 1024

let webpSupported = null

export function supportsWebp() {
  if (webpSupported !== null) return webpSupported
  const c = document.createElement('canvas')
  c.width = c.height = 1
  webpSupported = c.toDataURL('image/webp').startsWith('image/webp')
  return webpSupported
}

export function readFile(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = (e) => resolve(e.target.result)
    reader.onerror = reject
    reader.readAsDataURL(file)
  })
}

export function loadImage(src) {
  return new Promise((resolve, reject) => {
    const img = new Image()
    img.onload = () => resolve(img)
    img.onerror = reject
    img.src = src
  })
}

export function dataUrlToBlob(dataUrl) {
  const [head, body] = dataUrl.split(',')
  const mime = /data:([^;]+)/.exec(head)?.[1] || 'image/png'
  const binary = atob(body)
  const bytes = new Uint8Array(binary.length)
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i)
  return new Blob([bytes], { type: mime })
}

function drawWatermark(ctx, w, h, text) {
  const fontSize = Math.max(14, Math.round(Math.min(w, h) / 20))
  ctx.save()
  ctx.font = `600 ${fontSize}px Inter, 'Noto Sans SC', sans-serif`
  ctx.textAlign = 'center'
  ctx.textBaseline = 'middle'
  ctx.translate(w / 2, h / 2)
  ctx.rotate(-Math.PI / 6)
  ctx.fillStyle = 'rgba(110,110,110,.22)'
  ctx.strokeStyle = 'rgba(255,255,255,.35)'
  ctx.lineWidth = 2
  const gapX = ctx.measureText(text).width + 90
  const gapY = fontSize * 4.5
  for (let y = -h; y < h; y += gapY) {
    for (let x = -w; x < w; x += gapX) {
      ctx.strokeText(text, x, y)
      ctx.fillText(text, x, y)
    }
  }
  ctx.restore()
}

/** 重绘并返回 dataURL（保留透明度判定、白底填充、水印合成）。 */
export async function processImage(dataUrl, { resize = false, watermark = false, sourceType, text = '' } = {}) {
  const img = await loadImage(dataUrl)
  let w = img.naturalWidth || img.width
  let h = img.naturalHeight || img.height
  if (resize && Math.max(w, h) > MAX_EDGE) {
    const ratio = MAX_EDGE / Math.max(w, h)
    w = Math.round(w * ratio)
    h = Math.round(h * ratio)
  }

  const canvas = document.createElement('canvas')
  canvas.width = w
  canvas.height = h
  const ctx = canvas.getContext('2d')
  ctx.drawImage(img, 0, 0, w, h)

  let mime =
    sourceType === 'image/jpeg'
      ? 'image/jpeg'
      : sourceType === 'image/webp' && supportsWebp()
        ? 'image/webp'
        : 'image/png'

  if (mime === 'image/png') {
    try {
      const data = ctx.getImageData(0, 0, w, h).data
      let hasAlpha = false
      for (let i = 3; i < data.length; i += 4096) {
        if (data[i] < 255) {
          hasAlpha = true
          break
        }
      }
      if (!hasAlpha) mime = 'image/jpeg'
    } catch (e) {
      /* 取不到像素时保守保留 PNG */
    }
  }

  if (mime === 'image/jpeg') {
    ctx.globalCompositeOperation = 'destination-over'
    ctx.fillStyle = '#ffffff'
    ctx.fillRect(0, 0, w, h)
    ctx.globalCompositeOperation = 'source-over'
  }

  if (watermark) drawWatermark(ctx, w, h, text)

  return mime === 'image/png' ? canvas.toDataURL(mime) : canvas.toDataURL(mime, mime === 'image/webp' ? 0.82 : 0.85)
}

function renameExt(filename, mime) {
  const map = { 'image/jpeg': 'jpg', 'image/png': 'png', 'image/webp': 'webp', 'image/gif': 'gif', 'image/svg+xml': 'svg' }
  const ext = map[mime]
  if (!ext) return filename
  const base = filename.includes('.') ? filename.slice(0, filename.lastIndexOf('.')) : filename
  return `${base}.${ext}`
}

/**
 * 生成待上传文件与展示信息。
 * @returns {Promise<{file: File, compressed: boolean, watermarked: boolean, origSize: number, size: number, width: number, height: number, previewUrl: string}>}
 */
export async function prepareUpload(file, { compress = true, watermark = false, text = '' } = {}) {
  const isGif = file.type === 'image/gif'
  const isSvg = file.type === 'image/svg+xml'
  const needResize = compress && file.size > RESIZE_THRESHOLD
  const doWatermark = watermark && !isGif && !isSvg

  let outFile = file
  let previewUrl = URL.createObjectURL(file)
  let width = 0
  let height = 0

  if (needResize || doWatermark) {
    const raw = await readFile(file)
    const processed = await processImage(raw, {
      resize: needResize,
      watermark: doWatermark,
      sourceType: file.type,
      text
    })
    const blob = dataUrlToBlob(processed)
    outFile = new File([blob], renameExt(file.name, blob.type), { type: blob.type })
    URL.revokeObjectURL(previewUrl)
    previewUrl = URL.createObjectURL(outFile)
  }

  try {
    const img = await loadImage(previewUrl)
    width = img.naturalWidth || img.width
    height = img.naturalHeight || img.height
  } catch (e) {
    /* SVG 等场景宽高可能取不到，忽略 */
  }

  return {
    file: outFile,
    compressed: needResize,
    watermarked: doWatermark,
    origSize: file.size,
    size: outFile.size,
    width,
    height,
    previewUrl
  }
}