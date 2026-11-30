-- 修改购物车商品的规格（本质是换 SKU）：保留数量与加购时间，原子迁移
-- KEYS[1] = cart:{userId}:order
-- KEYS[2] = cart:{userId}:info
-- KEYS[3] = cart:{userId}:attr
-- KEYS[4] = cart:{userId}:qty
-- ARGV[1] = 旧 skuId
-- ARGV[2] = 新 skuId
-- ARGV[3] = 新商品信息 JSON
-- ARGV[4] = 新已选规格 JSON
-- ARGV[5] = 当前时间戳（毫秒），旧行没有 score 时兜底
-- ARGV[6] = 过期秒数
-- ARGV[7] = 单 SKU 最大数量
-- 返回：迁移后该行的最终数量

local orderKey = KEYS[1]
local infoKey = KEYS[2]
local attrKey = KEYS[3]
local qtyKey = KEYS[4]

local oldSkuId = tostring(ARGV[1])
local newSkuId = tostring(ARGV[2])
local now = tonumber(ARGV[5])
local expire = tonumber(ARGV[6])
local maxQty = tonumber(ARGV[7])

-- 旧行不存在，直接返回 -1，由调用方抛「购物车中不存在该商品」
local oldQty = redis.call('HGET', qtyKey, oldSkuId)
if oldQty == false then
    return -1
end
oldQty = tonumber(oldQty)

local newQty = tonumber(redis.call('HGET', qtyKey, newSkuId) or '0')

-- 保留原数量；目标 SKU 已在购物车里则数量相加
local finalQty = oldQty + newQty
if finalQty > maxQty then finalQty = maxQty end
if finalQty < 1 then finalQty = 1 end

-- 保留原来的加购时间
local score = redis.call('ZSCORE', orderKey, oldSkuId)
if not score then
    score = now
end

redis.call('ZREM', orderKey, oldSkuId)
redis.call('HDEL', infoKey, oldSkuId)
redis.call('HDEL', attrKey, oldSkuId)
redis.call('HDEL', qtyKey, oldSkuId)

redis.call('HSET', infoKey, newSkuId, ARGV[3])
redis.call('HSET', attrKey, newSkuId, ARGV[4])
redis.call('HSET', qtyKey, newSkuId, finalQty)
redis.call('ZADD', orderKey, score, newSkuId)

redis.call('EXPIRE', orderKey, expire)
redis.call('EXPIRE', infoKey, expire)
redis.call('EXPIRE', attrKey, expire)
redis.call('EXPIRE', qtyKey, expire)

return finalQty
