#!/bin/bash
# =============================================================================
# 喜推推 - 测试数据一键重置脚本
# 使用方式: chmod +x reset-test-data.sh && ./reset-test-data.sh
# =============================================================================

BASE="http://localhost:8080"

echo "=========================================="
echo "  喜推推 - 测试数据重置"
echo "=========================================="
echo ""

# 1. 重置所有技师为在线状态
echo "1/3 重置技师状态..."
RESET=$(curl -s -X POST "$BASE/api/store/technicians/reset-all" \
  -H "Authorization: Bearer mock-store-token")
echo "   $RESET"

echo ""

# 2. 确认技师状态
echo "2/3 当前技师列表："
curl -s "$BASE/api/technician/list" | \
  python3 -c "
import json, sys
data = json.load(sys.stdin)
for t in data.get('data', []):
    emoji = '🟢' if t['status'] == 'ONLINE' else ('🔴' if t['status'] == 'BUSY' else '⚫')
    print(f'   {emoji} ID={t[\"id\"]} {t[\"name\"]} ({t[\"status\"]}) ⭐{t[\"rating\"]}')
" 2>/dev/null || \
curl -s "$BASE/api/technician/list" | jq -r '.data[] | "   ID=\(.id) \(.name) (\(.status)) ⭐\(.rating)"'

echo ""

# 3. 仪表盘快照
echo "3/3 门店仪表盘数据："
curl -s "$BASE/api/store/dashboard/stats" \
  -H "Authorization: Bearer mock-store-token" | \
  python3 -c "
import json, sys
data = json.load(sys.stdin)['data']
print(f'   今日营收: ¥{data[\"todayRevenue\"]}')
print(f'   有效订单: {data[\"todayOrderCount\"]}')
print(f'   在线技师: {data[\"onlineTechnicianCount\"]}')
print(f'   好评率:   {data[\"goodRatingRate\"]}')
print(f'   待派单:   {data[\"pendingDispatchCount\"]}')
print(f'   服务中:   {data[\"inServiceCount\"]}')
print(f'   已完成:   {data[\"completedCount\"]}')
" 2>/dev/null || \
curl -s "$BASE/api/store/dashboard/stats" \
  -H "Authorization: Bearer mock-store-token" | jq '.data'

echo ""
echo "=========================================="
echo "  重置完成，可以开始冒烟测试！"
echo "=========================================="
