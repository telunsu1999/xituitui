/**
 * 首页 Mock 数据 — 全部使用 Data URI 本地图片
 */
function avatarSvg(initial, bg) {
  return 'data:image/svg+xml,' + encodeURIComponent(
    '<svg xmlns="http://www.w3.org/2000/svg" width="200" height="200"><rect width="200" height="200" fill="'+bg+'"/><text x="100" y="115" text-anchor="middle" fill="#fff" font-size="90" font-family="sans-serif" font-weight="bold">'+initial+'</text></svg>')
}

/** 顶部轮播图 */
export const banners = [
  { id: 1, image: 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="750" height="300"><defs><linearGradient id="b" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#e74c3c"/><stop offset="100%" stop-color="#c0392b"/></linearGradient></defs><rect width="750" height="300" fill="url(#b)"/><text x="375" y="150" text-anchor="middle" fill="#fff" font-size="28" font-family="sans-serif" font-weight="bold">新用户首单立减20元</text></svg>'), title: '新用户首单立减20元', link: '' },
  { id: 2, image: 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="750" height="300"><defs><linearGradient id="b" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#27ae60"/><stop offset="100%" stop-color="#1e8449"/></linearGradient></defs><rect width="750" height="300" fill="url(#b)"/><text x="375" y="150" text-anchor="middle" fill="#fff" font-size="28" font-family="sans-serif" font-weight="bold">夏季养生推拿特惠</text></svg>'), title: '夏季养生推拿特惠', link: '' },
  { id: 3, image: 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="750" height="300"><defs><linearGradient id="b" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#f39c12"/><stop offset="100%" stop-color="#d68910"/></linearGradient></defs><rect width="750" height="300" fill="url(#b)"/><text x="375" y="150" text-anchor="middle" fill="#fff" font-size="28" font-family="sans-serif" font-weight="bold">邀请好友得优惠券</text></svg>'), title: '邀请好友得优惠券', link: '' }
]

/** 服务分类 */
export const serviceCategories = [
  { id: 1, name: '全身推拿', icon: 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="64" height="64"><rect width="64" height="64" rx="12" fill="#fce4ec"/><text x="32" y="39" text-anchor="middle" font-size="30">💆</text></svg>') },
  { id: 2, name: '肩颈按摩', icon: 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="64" height="64"><rect width="64" height="64" rx="12" fill="#e3f2fd"/><text x="32" y="39" text-anchor="middle" font-size="30">💪</text></svg>') },
  { id: 3, name: '足疗保健', icon: 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="64" height="64"><rect width="64" height="64" rx="12" fill="#e8f5e9"/><text x="32" y="39" text-anchor="middle" font-size="30">🦶</text></svg>') },
  { id: 4, name: '拔罐刮痧', icon: 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="64" height="64"><rect width="64" height="64" rx="12" fill="#fff3e0"/><text x="32" y="39" text-anchor="middle" font-size="30">💨</text></svg>') },
  { id: 5, name: '艾灸理疗', icon: 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="64" height="64"><rect width="64" height="64" rx="12" fill="#f3e5f5"/><text x="32" y="39" text-anchor="middle" font-size="30">🔥</text></svg>') },
  { id: 6, name: '经络疏通', icon: 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="64" height="64"><rect width="64" height="64" rx="12" fill="#e0f2f1"/><text x="32" y="39" text-anchor="middle" font-size="30">🌀</text></svg>') },
  { id: 7, name: '小儿推拿', icon: 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="64" height="64"><rect width="64" height="64" rx="12" fill="#ede7f6"/><text x="32" y="39" text-anchor="middle" font-size="30">👶</text></svg>') },
  { id: 8, name: '正骨复位', icon: 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="64" height="64"><rect width="64" height="64" rx="12" fill="#fff8e1"/><text x="32" y="39" text-anchor="middle" font-size="30">🦴</text></svg>') }
]

/** 热门技师 */
export const hotTechnicians = [
  { id: 1, name: '王师傅', avatar: avatarSvg('王','#e74c3c'), rating: 4.8, serviceCount: 3260, skillNames: ['全身推拿','经络疏通'], experience: 8, storeName: '喜推推东城店', intro: '8年从业经验，擅长深层肌肉放松', status: 'ONLINE' },
  { id: 2, name: '小雅技师', avatar: avatarSvg('小','#3498db'), rating: 4.9, serviceCount: 5180, skillNames: ['肩颈按摩','头部理疗'], experience: 5, storeName: '喜推推西城店', intro: '手法轻柔细腻，擅长肩颈放松', status: 'ONLINE' },
  { id: 3, name: '李师傅', avatar: avatarSvg('李','#27ae60'), rating: 4.7, serviceCount: 1890, skillNames: ['足疗保健','全身推拿'], experience: 10, storeName: '喜推推朝阳店', intro: '10年老技师，力道精准', status: 'BUSY' },
  { id: 4, name: '阿强', avatar: avatarSvg('阿','#f39c12'), rating: 4.6, serviceCount: 920, skillNames: ['正骨复位','运动康复'], experience: 6, storeName: '喜推推海淀店', intro: '运动医学背景，擅长运动康复', status: 'ONLINE' }
]

/** 公告 */
export const notices = [
  { id: 1, text: '🎉 新店开业，全场服务 8 折优惠！' },
  { id: 2, text: '💡 夏季空调房久坐？来做个肩颈放松吧～' },
  { id: 3, text: '🏆 喜推推获评"2026年度优质生活服务平台"' }
]
