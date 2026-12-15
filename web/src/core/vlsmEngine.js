/**
 * Motor matemático real VLSM IPv4 (RFC 3021 /31 & /32) e IPv6 (128-bit BigInt)
 * + análisis de utilización CIDR y exportadores Cisco IOS CLI / CSV / Markdown.
 */

export function ipToInt(ip) {
  const octets = String(ip || '').trim().split('.');
  if (octets.length !== 4) throw new Error(`Dirección IPv4 inválida: "${ip}"`);
  let val = 0;
  for (const part of octets) {
    if (!/^\d+$/.test(part)) throw new Error(`Octeto inválido en "${ip}": "${part}"`);
    const n = Number(part);
    if (n < 0 || n > 255) throw new Error(`Octeto fuera de rango en "${ip}": ${n}`);
    val = (val * 256) + n;
  }
  return val >>> 0;
}

export function intToIp(val) {
  const v = val >>> 0;
  return `${(v >>> 24) & 255}.${(v >>> 16) & 255}.${(v >>> 8) & 255}.${v & 255}`;
}

export function prefixToMaskIPv4(prefix) {
  const p = Number(prefix);
  if (!Number.isInteger(p) || p < 0 || p > 32) throw new Error(`Prefijo IPv4 inválido: ${prefix}`);
  const mask = p === 0 ? 0 : ((0xFFFFFFFF << (32 - p)) >>> 0);
  return intToIp(mask);
}

export function prefixToWildcardIPv4(prefix) {
  const p = Number(prefix);
  if (!Number.isInteger(p) || p < 0 || p > 32) throw new Error(`Prefijo IPv4 inválido: ${prefix}`);
  const mask = p === 0 ? 0 : ((0xFFFFFFFF << (32 - p)) >>> 0);
  return intToIp((~mask) >>> 0);
}

function calcPrefixForHostsIPv4(hostsRequired, forceP2P31) {
  if (hostsRequired === 1) return 32;
  if (hostsRequired === 2 && forceP2P31) return 31;
  let n = 2;
  while (Math.pow(2, n) - 2 < hostsRequired) {
    n += 1;
  }
  return 32 - n;
}

function alignAddress(address, blockSize) {
  const rem = address % blockSize;
  return rem === 0 ? address : address + (blockSize - rem);
}

export function calculateIPv4(baseNetwork, basePrefix, requests) {
  const p = Number(basePrefix);
  if (!Number.isInteger(p) || p < 0 || p > 32) throw new Error('Prefijo base IPv4 inválido (0..32).');
  if (!Array.isArray(requests) || !requests.length) throw new Error('Agrega al menos una subred antes de calcular.');

  for (const r of requests) {
    if (!Number.isFinite(Number(r.hostsRequired)) || Number(r.hostsRequired) <= 0) {
      throw new Error(`La subred "${r.name || 'sin nombre'}" debe solicitar 1 o más hosts.`);
    }
  }

  const baseMask = p === 0 ? 0 : ((0xFFFFFFFF << (32 - p)) >>> 0);
  const baseNetworkStart = (ipToInt(baseNetwork) & baseMask) >>> 0;
  const baseBlockSize = Math.pow(2, 32 - p);

  // Sort estable descendente por hosts solicitados
  const sorted = requests
    .map((req, idx) => ({ ...req, hostsRequired: Number(req.hostsRequired), _idx: idx }))
    .sort((a, b) => (b.hostsRequired - a.hostsRequired) || (a._idx - b._idx));

  const sized = sorted.map((req) => {
    const prefix = calcPrefixForHostsIPv4(req.hostsRequired, Boolean(req.forceP2P31));
    const blockSize = Math.pow(2, 32 - prefix);
    return { req, prefix, blockSize };
  });

  const totalRequired = sized.reduce((acc, s) => acc + s.blockSize, 0);
  if (totalRequired > baseBlockSize) {
    throw new Error(
      `Espacio insuficiente en /${p}: se requieren ${totalRequired} direcciones y el bloque dispone de ${baseBlockSize}.`
    );
  }

  let nextFree = baseNetworkStart;
  return sized.map(({ req, prefix, blockSize }) => {
    const alignedStart = alignAddress(nextFree, blockSize);
    const networkAddress = alignedStart;
    const broadcastAddress = alignedStart + blockSize - 1;

    let firstUsable;
    let lastUsable;
    let hostsAvailable;
    if (blockSize === 1) {
      firstUsable = networkAddress;
      lastUsable = networkAddress;
      hostsAvailable = 1;
    } else if (blockSize === 2) {
      firstUsable = networkAddress;
      lastUsable = broadcastAddress;
      hostsAvailable = 2;
    } else {
      firstUsable = networkAddress + 1;
      lastUsable = broadcastAddress - 1;
      hostsAvailable = blockSize - 2;
    }

    nextFree = alignedStart + blockSize;
    return {
      name: req.name || 'Subred',
      hostsRequired: req.hostsRequired,
      hostsAvailable,
      prefix,
      mask: prefixToMaskIPv4(prefix),
      wildcard: prefixToWildcardIPv4(prefix),
      blockSize,
      networkAddress: intToIp(networkAddress),
      firstUsable: intToIp(firstUsable),
      lastUsable: intToIp(lastUsable),
      broadcastAddress: intToIp(broadcastAddress)
    };
  });
}

export function analyzeIPv4Utilization(baseNetwork, basePrefix, results = []) {
  const p = Number(basePrefix);
  const baseMask = p === 0 ? 0 : ((0xFFFFFFFF << (32 - p)) >>> 0);
  const baseStart = (ipToInt(baseNetwork) & baseMask) >>> 0;
  const totalBlockAddresses = Math.pow(2, 32 - p);
  const baseEnd = baseStart + totalBlockAddresses - 1;

  const allocatedAddresses = results.reduce((acc, s) => acc + Math.pow(2, 32 - s.prefix), 0);
  const freeAddresses = Math.max(0, totalBlockAddresses - allocatedAddresses);
  const utilizationPercent = totalBlockAddresses > 0
    ? Number(((allocatedAddresses / totalBlockAddresses) * 100).toFixed(1))
    : 0;

  let lastEnd = baseStart - 1;
  for (const r of results) {
    const end = ipToInt(r.networkAddress) + Math.pow(2, 32 - r.prefix) - 1;
    if (end > lastEnd) lastEnd = end;
  }

  const freeCidrBlocks = [];
  let cursor = lastEnd + 1;
  while (cursor <= baseEnd) {
    const remaining = baseEnd - cursor + 1;
    let hostBits = 32;
    while (hostBits > 0) {
      const sz = Math.pow(2, hostBits);
      if (sz <= remaining && cursor % sz === 0) break;
      hostBits -= 1;
    }
    const sz = Math.pow(2, hostBits);
    freeCidrBlocks.push(`${intToIp(cursor)}/${32 - hostBits}`);
    cursor += sz;
  }

  return {
    totalBlockAddresses,
    allocatedAddresses,
    freeAddresses,
    utilizationPercent,
    freeCidrBlocks
  };
}

// --- Motor IPv6 128-bit BigInt ---

export function ipv6ToBigInt(addr) {
  const raw = String(addr || '').trim().toLowerCase();
  if (!raw) throw new Error('Dirección IPv6 vacía.');
  const doubleColons = raw.split('::');
  if (doubleColons.length > 2) throw new Error(`IPv6 inválida (múltiples '::'): ${addr}`);

  let groups = [];
  if (doubleColons.length === 2) {
    const left = doubleColons[0] ? doubleColons[0].split(':') : [];
    const right = doubleColons[1] ? doubleColons[1].split(':') : [];
    const missing = 8 - (left.length + right.length);
    if (missing < 1) throw new Error(`IPv6 inválida: ${addr}`);
    groups = [...left, ...Array(missing).fill('0'), ...right];
  } else {
    groups = raw.split(':');
    if (groups.length !== 8) throw new Error(`IPv6 debe tener 8 hextetos o '::': ${addr}`);
  }

  let acc = 0n;
  for (const g of groups) {
    if (!/^[0-9a-f]{1,4}$/.test(g)) throw new Error(`Hexteto IPv6 inválido: "${g}"`);
    acc = (acc << 16n) | BigInt(parseInt(g, 16));
  }
  return acc;
}

export function bigIntToIpv6(val) {
  const hextets = [];
  let temp = val;
  for (let i = 0; i < 8; i++) {
    hextets.unshift(Number(temp & 0xFFFFn).toString(16));
    temp >>= 16n;
  }

  // Compresión canónica RFC 5952 de la secuencia más larga de ceros (> 1)
  let bestStart = -1;
  let bestLen = 0;
  let curStart = -1;
  let curLen = 0;
  for (let i = 0; i < 8; i++) {
    if (hextets[i] === '0') {
      if (curStart === -1) curStart = i;
      curLen += 1;
      if (curLen > bestLen) {
        bestLen = curLen;
        bestStart = curStart;
      }
    } else {
      curStart = -1;
      curLen = 0;
    }
  }

  if (bestLen <= 1) return hextets.join(':');
  const left = hextets.slice(0, bestStart).join(':');
  const right = hextets.slice(bestStart + bestLen).join(':');
  return `${left}::${right}`;
}

function calcPrefixIPv6(addressesRequired, forceP2P) {
  if (addressesRequired === 1) return 128;
  if (addressesRequired === 2 && forceP2P) return 127;
  // Subred estándar /64 salvo requerimientos superiores a 2^64 (imposible en int JS) o P2P
  if (addressesRequired <= 65536) return 64;
  return 64;
}

export function calculateIPv6(baseNetwork, basePrefix, requests) {
  const p = Number(basePrefix);
  if (!Number.isInteger(p) || p < 0 || p > 128) throw new Error('Prefijo base IPv6 inválido (0..128).');
  if (!Array.isArray(requests) || !requests.length) throw new Error('Agrega al menos una subred antes de calcular.');

  for (const r of requests) {
    if (!Number.isFinite(Number(r.hostsRequired)) || Number(r.hostsRequired) <= 0) {
      throw new Error(`La subred "${r.name || 'sin nombre'}" debe solicitar 1 o más direcciones.`);
    }
  }

  const maskShift = BigInt(128 - p);
  const baseMask = p === 0 ? 0n : (((1n << 128n) - 1n) ^ ((1n << maskShift) - 1n));
  const baseStart = ipv6ToBigInt(baseNetwork) & baseMask;
  const baseBlockSize = 1n << maskShift;

  const sorted = requests
    .map((req, idx) => ({ ...req, hostsRequired: Number(req.hostsRequired), _idx: idx }))
    .sort((a, b) => (b.hostsRequired - a.hostsRequired) || (a._idx - b._idx));

  const sized = sorted.map((req) => {
    const prefix = calcPrefixIPv6(req.hostsRequired, Boolean(req.forceP2P31));
    const blockSize = 1n << BigInt(128 - prefix);
    return { req, prefix, blockSize };
  });

  const totalRequired = sized.reduce((acc, s) => acc + s.blockSize, 0n);
  if (totalRequired > baseBlockSize) {
    throw new Error(`El bloque IPv6 /${p} es insuficiente para todas las subredes solicitadas.`);
  }

  let nextFree = baseStart;
  return sized.map(({ req, prefix, blockSize }) => {
    const rem = nextFree % blockSize;
    const alignedStart = rem === 0n ? nextFree : nextFree + (blockSize - rem);
    const lastAddr = alignedStart + blockSize - 1n;
    const firstUsable = blockSize > 1n ? alignedStart + 1n : alignedStart;
    nextFree = alignedStart + blockSize;

    const assignmentType = prefix >= 127 ? 'Enlace P2P' : req.hostsRequired > 100 ? 'SLAAC /64' : 'DHCPv6 / SLAAC';

    return {
      name: req.name || 'Subred IPv6',
      hostsRequired: req.hostsRequired,
      prefix,
      networkAddress: bigIntToIpv6(alignedStart),
      firstUsableReference: bigIntToIpv6(firstUsable),
      lastAddressReference: bigIntToIpv6(lastAddr),
      assignmentType
    };
  });
}

// --- Exportadores Cisco IOS, Markdown & CSV ---

export function exportCiscoIosIPv4(baseCidr, results = [], parentInterface = 'GigabitEthernet0/0') {
  const lines = [
    '! =========================================================',
    `! Cisco IOS Router-on-a-Stick Config — Red Base ${baseCidr}`,
    '! Generado por Calculadora VLSM Studio v2.0',
    '! =========================================================',
    'configure terminal',
    `interface ${parentInterface}`,
    ' no shutdown',
    '!'
  ];

  results.forEach((s, idx) => {
    const vlanId = (idx + 1) * 10;
    const mask = s.mask || prefixToMaskIPv4(s.prefix);
    lines.push(
      `interface ${parentInterface}.${vlanId}`,
      ` description ${s.name} (/${s.prefix} - ${s.hostsAvailable} hosts)`,
      ` encapsulation dot1Q ${vlanId}`,
      ` ip address ${s.firstUsable} ${mask}`,
      ' no shutdown',
      '!'
    );
  });

  results
    .filter((s) => s.prefix < 31)
    .forEach((s, idx) => {
      const slug = String(s.name || `POOL_${idx + 1}`)
        .trim()
        .replace(/[^A-Za-z0-9_-]+/g, '_')
        .replace(/^_+|_+$/g, '')
        .toUpperCase() || `POOL_${idx + 1}`;
      const mask = s.mask || prefixToMaskIPv4(s.prefix);
      lines.push(
        `ip dhcp excluded-address ${s.firstUsable}`,
        `ip dhcp pool ${slug}`,
        ` network ${s.networkAddress} ${mask}`,
        ` default-router ${s.firstUsable}`,
        '!'
      );
    });

  lines.push('end', 'write memory');
  return lines.join('\n');
}

export function exportCiscoIosIPv6(baseCidr, results = [], parentInterface = 'GigabitEthernet0/0') {
  const lines = [
    '! =========================================================',
    `! Cisco IOS IPv6 Config — Red Base ${baseCidr}`,
    '! =========================================================',
    'configure terminal',
    'ipv6 unicast-routing',
    `interface ${parentInterface}`,
    ' no shutdown',
    '!'
  ];

  results.forEach((s, idx) => {
    const vlanId = (idx + 1) * 10;
    lines.push(
      `interface ${parentInterface}.${vlanId}`,
      ` description ${s.name} (/${s.prefix} - ${s.assignmentType})`,
      ` encapsulation dot1Q ${vlanId}`,
      ` ipv6 address ${s.firstUsableReference}/${s.prefix}`,
      ' no shutdown',
      '!'
    );
  });

  lines.push('end');
  return lines.join('\n');
}

export function exportCsvIPv4(results = []) {
  const rows = [
    'Subred,Prefijo,Mascara,Wildcard,Red,Primera_Usable,Ultima_Usable,Broadcast,Hosts_Req,Hosts_Disp'
  ];
  for (const s of results) {
    const escaped = String(s.name || '').replace(/"/g, '""');
    rows.push(
      `"${escaped}",/${s.prefix},${s.mask || prefixToMaskIPv4(s.prefix)},${s.wildcard || prefixToWildcardIPv4(s.prefix)},${s.networkAddress},${s.firstUsable},${s.lastUsable},${s.broadcastAddress},${s.hostsRequired},${s.hostsAvailable}`
    );
  }
  return rows.join('\n');
}

export function exportMarkdownIPv4(baseCidr, results = []) {
  const lines = [
    `# Plan de Direccionamiento VLSM IPv4 (\`${baseCidr}\`)`,
    '',
    '| Subred | Prefijo | Máscara | Red | Rango Usable | Broadcast | Req / Disp |',
    '| :--- | :---: | :--- | :--- | :--- | :--- | :---: |'
  ];
  for (const s of results) {
    lines.push(
      `| ${s.name} | \`/${s.prefix}\` | \`${s.mask || prefixToMaskIPv4(s.prefix)}\` | \`${s.networkAddress}\` | \`${s.firstUsable} – ${s.lastUsable}\` | \`${s.broadcastAddress}\` | ${s.hostsRequired} / ${s.hostsAvailable} |`
    );
  }
  return lines.join('\n');
}

export function exportMarkdownIPv6(baseCidr, results = []) {
  const lines = [
    `# Plan de Direccionamiento VLSM IPv6 (\`${baseCidr}\`)`,
    '',
    '| Subred | Prefijo | Red Base | Primera Ref. | Última Ref. | Tipo |',
    '| :--- | :---: | :--- | :--- | :--- | :--- |'
  ];
  for (const s of results) {
    lines.push(
      `| ${s.name} | \`/${s.prefix}\` | \`${s.networkAddress}\` | \`${s.firstUsableReference}\` | \`${s.lastAddressReference}\` | ${s.assignmentType} |`
    );
  }
  return lines.join('\n');
}
