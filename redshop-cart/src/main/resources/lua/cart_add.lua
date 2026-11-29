-- 加入购物车 / 累加数量
-- KEYS[1] = cart:{userId}
-- ARGV[1] = skuId
-- ARGV[2] = 本次增加的数量（delta）
-- ARGV[3] = 购物车项 JSON（quantity 固定为 0，其余为商品信息快照）
-- ARGV[4] = 当前时间戳（毫秒），作为新成员的 score
-- ARGV[5] = 过期秒数
-- ARGV[6] = 单 SKU 最大数量
-- 返回：该 SKU 操作后的最终数量

local key = KEYS[1]
local skuId = tostring(ARGV[1])
local delta = tonumber(ARGV[2])
local payload = ARGV[3]
local now = tonumber(ARGV[4])
local expire = tonumber(ARGV[5])
local maxQty = tonumber(ARGV[6])

-- 已存在则沿用原 score（即首次加购时间），只替换 member 里的 quantity
local members = redis.call('ZRANGE', key, 0, -1)
for i = 1, #members do
    local ok, item = pcall(cjson.decode, members[i])
    if ok and item['skuId'] ~= nil and tostring(item['skuId']) == skuId then
        local finalQty = (tonumber(item['quantity']) or 0) + delta
        if finalQty > maxQty then finalQty = maxQty end
        if finalQty < 1 then finalQty = 1 end

        local score = redis.call('ZSCORE', key, members[i])
        local newPayload = string.gsub(payload, '"quantity":%d+', '"quantity":' .. finalQty)
        redis.call('ZREM', key, members[i])
        redis.call('ZADD', key, tonumber(score), newPayload)
        redis.call('EXPIRE', key, expire)
        return finalQty
    end
end

-- 不存在则新增
local finalQty = delta
if finalQty > maxQty then finalQty = maxQty end
if finalQty < 1 then finalQty = 1 end
local newPayload = string.gsub(payload, '"quantity":%d+', '"quantity":' .. finalQty)
redis.call('ZADD', key, now, newPayload)
redis.call('EXPIRE', key, expire)
return finalQty
