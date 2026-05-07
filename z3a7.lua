local LZWBinFa = {}
LZWBinFa.__index = LZWBinFa

function LZWBinFa.new()
    local self = setmetatable({}, LZWBinFa)
    self.gyoker = { betu = '/', balNulla = nil, jobbEgy = nil }
    self.fa = self.gyoker
    
    self.melyseg = 0
    self.maxMelyseg = 0
    self.atlagosszeg = 0
    self.atlagdb = 0
    self.atlag = 0.0
    self.szorasosszeg = 0.0
    self.szoras = 0.0
    
    return self
end

function LZWBinFa:push(b)
    if b == '0' then
        if not self.fa.balNulla then
            local uj = { betu = '0', balNulla = nil, jobbEgy = nil }
            self.fa.balNulla = uj
            self.fa = self.gyoker
        else
            self.fa = self.fa.balNulla
        end
    else
        if not self.fa.jobbEgy then
            local uj = { betu = '1', balNulla = nil, jobbEgy = nil }
            self.fa.jobbEgy = uj
            self.fa = self.gyoker
        else
            self.fa = self.fa.jobbEgy
        end
    end
end


function LZWBinFa:kiir(outFile)
    self.melyseg = 0
    self:_kiir(self.gyoker, outFile)
end

function LZWBinFa:_kiir(elem, outFile)
    if elem ~= nil then
        self.melyseg = self.melyseg + 1
        self:_kiir(elem.jobbEgy, outFile)
        
        local kotojelek = string.rep("---", self.melyseg)
        outFile:write(kotojelek .. elem.betu .. "(" .. (self.melyseg - 1) .. ")\n")
        
        self:_kiir(elem.balNulla, outFile)
        self.melyseg = self.melyseg - 1
    end
end


function LZWBinFa:getMelyseg()
    self.melyseg = 0
    self.maxMelyseg = 0
    self:_rmelyseg(self.gyoker)
    return self.maxMelyseg - 1
end

function LZWBinFa:_rmelyseg(elem)
    if elem ~= nil then
        self.melyseg = self.melyseg + 1
        if self.melyseg > self.maxMelyseg then
            self.maxMelyseg = self.melyseg
        end
        self:_rmelyseg(elem.jobbEgy)
        self:_rmelyseg(elem.balNulla)
        self.melyseg = self.melyseg - 1
    end
end

function LZWBinFa:getAtlag()
    self.melyseg = 0
    self.atlagosszeg = 0
    self.atlagdb = 0
    self:_ratlag(self.gyoker)
    self.atlag = self.atlagosszeg / self.atlagdb
    return self.atlag
end

function LZWBinFa:_ratlag(elem)
    if elem ~= nil then
        self.melyseg = self.melyseg + 1
        self:_ratlag(elem.jobbEgy)
        self:_ratlag(elem.balNulla)
        self.melyseg = self.melyseg - 1
        if elem.jobbEgy == nil and elem.balNulla == nil then
            self.atlagdb = self.atlagdb + 1
            self.atlagosszeg = self.atlagosszeg + self.melyseg
        end
    end
end

function LZWBinFa:getSzoras()
    self.atlag = self:getAtlag()
    self.szorasosszeg = 0.0
    self.melyseg = 0
    self.atlagdb = 0
    self:_rszoras(self.gyoker)
    
    if self.atlagdb - 1 > 0 then
        self.szoras = math.sqrt(self.szorasosszeg / (self.atlagdb - 1))
    else
        self.szoras = math.sqrt(self.szorasosszeg)
    end
    return self.szoras
end

function LZWBinFa:_rszoras(elem)
    if elem ~= nil then
        self.melyseg = self.melyseg + 1
        self:_rszoras(elem.jobbEgy)
        self:_rszoras(elem.balNulla)
        self.melyseg = self.melyseg - 1
        if elem.jobbEgy == nil and elem.balNulla == nil then
            self.atlagdb = self.atlagdb + 1
            self.szorasosszeg = self.szorasosszeg + ((self.melyseg - self.atlag) ^ 2)
        end
    end
end


local function usage()
    print("Usage: lua z3a7.lua in_file -o out_file")
end

if #arg ~= 3 or arg[2] ~= "-o" then
    usage()
    os.exit(-1)
end

local in_file_name = arg[1]
local out_file_name = arg[3]
local beFile = io.open(in_file_name, "rb")
if not beFile then
    print(in_file_name .. " nem letezik...")
    usage()
    os.exit(-3)
end

local kiFile = io.open(out_file_name, "w")

local binFa = LZWBinFa.new()

while true do
    local char = beFile:read(1)
    if not char or string.byte(char) == 0x0a then
        break
    end
end

local kommentben = false

while true do
    local char = beFile:read(1)
    if not char then break end
    
    local b = string.byte(char)
    
    if b == 0x3e then
        kommentben = true
    elseif b == 0x0a then
        kommentben = false
    elseif not kommentben then
        if b ~= 0x4e then
            for i = 1, 8 do
                if (b & 0x80) ~= 0 then
                    binFa:push('1')
                else
                    binFa:push('0')
                end
                b = (b << 1) & 0xFF
            end
        end
    end
end

binFa:kiir(kiFile)
kiFile:write("depth = " .. binFa:getMelyseg() .. "\n")
kiFile:write("mean = " .. binFa:getAtlag() .. "\n")
kiFile:write("var = " .. binFa:getSzoras() .. "\n")

kiFile:close()
beFile:close()
