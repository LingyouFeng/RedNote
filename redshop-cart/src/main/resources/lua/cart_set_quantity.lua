-- 修改购物车中某个 SKU 的数量（覆盖为指定值）
-- KEYS[1] = cart:{userId}
-- ARGV[1] = skuId
-- ARGV[2] = 新的数量
-- ARGV[3] = 过期秒数
-- 返回：1 成功，0 购物车中不存在该 SKU

local key = KEYS[1]
local skuId = tostring(ARGV[1])
local quantity = tonumber(ARGV[2])
local expire = tonumber(ARGV[3])

local members = redis.call('ZRANGE', key, 0, -1)
for i = 1, #members do
    local ok, item = pcall(cjson.decode, members[i])
    if ok and item['skuId'] ~= nil and tostring(item['skuId']) == skuId then
        local score = redis.call('ZSCORE', key, members[i])
        local newPayload = string.gsub(members[i], '"quantity":%d+', '"quantity":' .. quantity)
        redis.call('ZREM', key, members[i])
        redis.call('ZADD', key, tonumber(score), newPayload)
        redis.call('EXPIRE', key, expire)
        return 1
    end
end
return 0
