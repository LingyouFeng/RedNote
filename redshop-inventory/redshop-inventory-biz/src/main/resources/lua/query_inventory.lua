-- 查询商品 sku 的可售库存（分桶求和）
-- KEYS[1] = inventory:{skuId}:bucket
-- ARGV[1] = totalBuckets   总桶数
-- 返回：-1 表示分桶未预热（调用方需回源 DB 并预热）；否则返回可售总量

local baseKey = KEYS[1]
local buckets = tonumber(ARGV[1])

local keys = {}
for i = 1, buckets do
    keys[i] = baseKey .. ":" .. i
end

local unpack = unpack or table.unpack

-- 一个桶都不存在 => 未预热，返回 -1 与"售罄(0)"区分开
if redis.call("EXISTS", unpack(keys)) == 0 then
    return -1
end

local vals = redis.call("MGET", unpack(keys))

local sum = 0
for i = 1, buckets do
    local n = tonumber(vals[i]) or 0
    sum = sum + n
end

return sum
