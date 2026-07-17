/**
 * 订单 Mock 数据 — 本地占位图
 */
function detImg(id, w, h) {
  const colors = ['#fce4ec','#e3f2fd','#e8f5e9','#fff3e0','#f3e5f5']
  const idx = id % colors.length
  return 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="'+w+'" height="'+h+'"><rect width="'+w+'" height="'+h+'" fill="'+colors[idx]+'"/><text x="'+w/2+'" y="'+h/2+'" text-anchor="middle" font-size="'+h*0.2+'">💆</text><text x="'+w/2+'" y="'+h*0.65+'" text-anchor="middle" fill="#969799" font-size="'+h*0.06+'" font-family="sans-serif">服务预览图 '+(id)+'</text></svg>')
}

export const serviceItems = [
  { id: 1, name: '全身推拿', price: 198.00, duration: 60, image: detImg(1,750,400), images: [detImg(1,750,400),detImg(1,750,400),detImg(1,750,400)],
    description: '经典全身推拿，覆盖头、颈、肩、背、腰、腿六大部位。采用中医推拿手法，配合精油按摩，有效缓解全身疲劳，改善睡眠质量。',
    tags: ['热门','新客立减','全身放松'], salesCount: 12860 },
  { id: 2, name: '肩颈按摩', price: 128.00, duration: 30, image: detImg(2,750,400), images: [detImg(2,750,400),detImg(2,750,400)],
    description: '针对肩颈部穴位和肌肉进行专业按摩，缓解长时间伏案导致的肩颈酸痛、僵硬。',
    tags: ['爆款','办公室必备'], salesCount: 25600 },
  { id: 3, name: '足疗保健', price: 168.00, duration: 45, image: detImg(3,750,400), images: [detImg(3,750,400),detImg(3,750,400)],
    description: '传统中医足底穴位按摩，结合现代足疗手法。包含中药泡脚、足底按摩、小腿放松三个环节。',
    tags: ['养生','中药泡脚'], salesCount: 8900 }
]

export const timeSlots = [
  { value: '09:00', text: '09:00 - 10:00' }, { value: '10:00', text: '10:00 - 11:00' },
  { value: '11:00', text: '11:00 - 12:00' }, { value: '13:00', text: '13:00 - 14:00' },
  { value: '14:00', text: '14:00 - 15:00' }, { value: '15:00', text: '15:00 - 16:00' },
  { value: '16:00', text: '16:00 - 17:00' }, { value: '17:00', text: '17:00 - 18:00' },
]

export const currentUser = {
  id: 1, nickname: '张三', phone: '138****8000',
  avatar: 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="200" height="200"><rect width="200" height="200" fill="#3498db"/><text x="100" y="115" text-anchor="middle" fill="#fff" font-size="90" font-family="sans-serif" font-weight="bold">张</text></svg>'),
  memberLevel: 1, couponCount: 3
}
