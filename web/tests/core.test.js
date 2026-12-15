import test from 'node:test';
import assert from 'node:assert/strict';

import {
  analyzeIPv4Utilization,
  calculateIPv4,
  calculateIPv6,
  exportCiscoIosIPv4,
  exportCiscoIosIPv6,
  exportCsvIPv4,
  exportMarkdownIPv4
} from '../src/core/vlsmEngine.js';

test('IPv4 masks base network, handles RFC 3021 /31 & /32, and decomposes exact free CIDR blocks', () => {
  const res = calculateIPv4('192.168.10.99', 24, [
    { name: 'Ventas', hostsRequired: 100 },
    { name: 'WAN P2P', hostsRequired: 2, forceP2P31: true },
    { name: 'Sistemas', hostsRequired: 50 },
    { name: 'Loopback', hostsRequired: 1 }
  ]);

  // Orden descendente estable: Ventas (/25), Sistemas (/26), WAN P2P (/31), Loopback (/32)
  assert.equal(res[0].networkAddress, '192.168.10.0');
  assert.equal(res[0].prefix, 25);
  assert.equal(res[1].networkAddress, '192.168.10.128');
  assert.equal(res[1].prefix, 26);
  assert.equal(res[2].prefix, 31);
  assert.equal(res[2].hostsAvailable, 2);
  assert.equal(res[3].prefix, 32);
  assert.equal(res[3].hostsAvailable, 1);

  const stats = analyzeIPv4Utilization('192.168.10.0', 24, [res[0], res[1]]);
  assert.equal(stats.allocatedAddresses, 192);
  assert.equal(stats.freeAddresses, 64);
  assert.deepEqual(stats.freeCidrBlocks, ['192.168.10.192/26']);

  assert.throws(() => calculateIPv4('192.168.1.0', 28, [{ name: 'Grande', hostsRequired: 30 }]), /Espacio insuficiente/);
});

test('IPv6 128-bit BigInt calculates subnets and exports Cisco IOS / CSV / Markdown', () => {
  const v6 = calculateIPv6('2001:db8:acad::', 48, [
    { name: 'Campus Principal', hostsRequired: 500 },
    { name: 'Enlace Troncal', hostsRequired: 2, forceP2P31: true }
  ]);
  assert.equal(v6[0].prefix, 64);
  assert.equal(v6[0].networkAddress, '2001:db8:acad::');
  assert.equal(v6[1].prefix, 127);

  const ciscoV6 = exportCiscoIosIPv6('2001:db8:acad::/48', v6);
  assert.match(ciscoV6, /ipv6 unicast-routing/);

  const v4 = calculateIPv4('10.0.0.0', 24, [{ name: 'LAN', hostsRequired: 60 }, { name: 'WAN', hostsRequired: 2, forceP2P31: true }]);
  const ciscoV4 = exportCiscoIosIPv4('10.0.0.0/24', v4);
  assert.match(ciscoV4, /interface GigabitEthernet0\/0\.10/);
  assert.match(ciscoV4, /ip dhcp pool LAN/);
  assert.doesNotMatch(ciscoV4, /ip dhcp pool WAN/);
  assert.match(exportCsvIPv4(v4), /"LAN",\/26,255\.255\.255\.192/);
  assert.match(exportMarkdownIPv4('10.0.0.0/24', v4), /Plan de Direccionamiento VLSM IPv4/);
});
