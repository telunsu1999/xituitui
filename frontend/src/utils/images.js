/**
 * 本地占位图工具 — 零外部依赖，全部使用 Data URI
 */
// 带文字首字母的彩色头像 SVG (100x100)
export function avatarUrl(name, size = 100) {
  const initial = name ? name.charAt(0) : '?'
  const colors = ['#e74c3c','#3498db','#27ae60','#f39c12','#9b59b6','#1abc9c','#e67e22','#2ecc71']
  const idx = name ? name.charCodeAt(0) % colors.length : 0
  return svgDataUri(`
    <svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}" viewBox="0 0 ${size} ${size}">
      <rect width="${size}" height="${size}" fill="${colors[idx]}"/>
      <text x="50%" y="55%" dominant-baseline="middle" text-anchor="middle"
            fill="#fff" font-size="${size * 0.45}px" font-family="sans-serif" font-weight="bold">${initial}</text>
    </svg>`)
}

// 服务图片占位 SVG (带图标)
export function serviceImageUrl(name, w = 750, h = 400) {
  const emoji = { '全身推拿':'💆','肩颈按摩':'💪','足疗保健':'🦶','拔罐刮痧':'🫙','经络疏通':'🌀' }[name] || '💆'
  return svgDataUri(`
    <svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 ${w} ${h}">
      <rect width="${w}" height="${h}" fill="#f5f6fa"/>
      <text x="50%" y="45%" text-anchor="middle" font-size="${h*0.2}px">${emoji}</text>
      <text x="50%" y="65%" text-anchor="middle" fill="#969799" font-size="${h*0.06}px" font-family="sans-serif">${name}</text>
    </svg>`)
}

// 轮播图占位 SVG
export function bannerImageUrl(title, w = 750, h = 300) {
  return svgDataUri(`
    <svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 ${w} ${h}">
      <defs><linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="#e74c3c"/><stop offset="100%" stop-color="#c0392b"/>
      </linearGradient></defs>
      <rect width="${w}" height="${h}" fill="url(#bg)"/>
      <text x="50%" y="50%" text-anchor="middle" fill="#fff" font-size="${h*0.08}px" font-family="sans-serif" font-weight="bold">${title}</text>
    </svg>`)
}

// 分类图标 (Vant 风格彩色方块)
const CAT_COLORS = ['#e74c3c','#3498db','#27ae60','#f39c12','#9b59b6','#1abc9c','#e67e22','#2ecc71']
export function categoryIconUrl(name, size = 64) {
  const idx = (name || '推').charCodeAt(0) % CAT_COLORS.length
  const emoji = { '推拿按摩':'💆','全身推拿':'💆','肩颈按摩':'💆‍♀️','足疗保健':'🦶','拔罐刮痧':'🫙','艾灸理疗':'🔥','经络疏通':'🌀','小儿推拿':'👶','正骨复位':'🦴','传统理疗':'🪭','专项服务':'🎯' }[name] || '💆'
  return svgDataUri(`
    <svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}" viewBox="0 0 ${size} ${size}">
      <rect width="${size}" height="${size}" rx="12" fill="${CAT_COLORS[idx]}"/>
      <text x="50%" y="55%" text-anchor="middle" font-size="${size*0.5}px">${emoji}</text>
    </svg>`)
}

// 服务详情大图 (带描述)
export function detailImageUrl(name, seed = 'a', w = 750, h = 400) {
  const colors = ['#ffeaa7','#dfe6e9','#fab1a0','#81ecec','#a29bfe','#fd79a8']
  const idx = seed.charCodeAt(0) % colors.length
  return svgDataUri(`
    <svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 ${w} ${h}">
      <rect width="${w}" height="${h}" fill="${colors[idx]}"/>
      <text x="50%" y="50%" text-anchor="middle" font-size="${h*0.12}px">💆</text>
    </svg>`)
}

// SVG → Data URI
function svgDataUri(svg) {
  const cleaned = svg.replace(/\n\s*/g, '')
  return 'data:image/svg+xml,' + encodeURIComponent(cleaned)
}
