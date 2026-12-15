import React, { useMemo, useState } from 'react';
import { Network, Plus, Trash2, Copy, Download, Terminal, Sparkles } from 'lucide-react';
import {
  analyzeIPv4Utilization,
  calculateIPv4,
  calculateIPv6,
  exportCiscoIosIPv4,
  exportCiscoIosIPv6,
  exportCsvIPv4,
  exportMarkdownIPv4,
  exportMarkdownIPv6
} from './core/vlsmEngine.js';

const PRESETS = {
  campus: {
    label: 'Campus Universitario IPv4',
    mode: 'IPv4',
    baseNetwork: '172.16.0.0',
    basePrefix: 22,
    requests: [
      { id: 1, name: 'Laboratorios Estudiantes', hostsRequired: 400, forceP2P31: false },
      { id: 2, name: 'Wi-Fi Docentes', hostsRequired: 120, forceP2P31: false },
      { id: 3, name: 'Servidores & NOC', hostsRequired: 25, forceP2P31: false },
      { id: 4, name: 'Enlace Troncal Core', hostsRequired: 2, forceP2P31: true }
    ]
  },
  office: {
    label: 'Oficina Multi-VLAN (/24)',
    mode: 'IPv4',
    baseNetwork: '192.168.10.0',
    basePrefix: 24,
    requests: [
      { id: 1, name: 'Ventas & Atención', hostsRequired: 100, forceP2P31: false },
      { id: 2, name: 'Ingeniería TI', hostsRequired: 50, forceP2P31: false },
      { id: 3, name: 'Gerencia', hostsRequired: 12, forceP2P31: false },
      { id: 4, name: 'Enlace WAN ISP', hostsRequired: 2, forceP2P31: true }
    ]
  },
  ipv6: {
    label: 'Red Académica IPv6 (/48)',
    mode: 'IPv6',
    baseNetwork: '2001:db8:acad::',
    basePrefix: 48,
    requests: [
      { id: 1, name: 'Facultad Tecnología', hostsRequired: 500, forceP2P31: false },
      { id: 2, name: 'Centro Cómputo', hostsRequired: 80, forceP2P31: false },
      { id: 3, name: 'Enlace Router P2P', hostsRequired: 2, forceP2P31: true }
    ]
  }
};

const SEGMENT_COLORS = ['#0ea5e9', '#10b981', '#8b5cf6', '#f59e0b', '#ec4899', '#06b6d4'];

export default function App() {
  const [mode, setMode] = useState('IPv4');
  const [baseNetwork, setBaseNetwork] = useState('192.168.10.0');
  const [basePrefix, setBasePrefix] = useState(24);
  const [requests, setRequests] = useState(PRESETS.office.requests);
  const [exportTab, setExportTab] = useState('cisco');
  const [copiedMsg, setCopiedMsg] = useState('');

  const applyPreset = (key) => {
    const p = PRESETS[key];
    setMode(p.mode);
    setBaseNetwork(p.baseNetwork);
    setBasePrefix(p.basePrefix);
    setRequests(p.requests.map((r) => ({ ...r })));
    setCopiedMsg('');
  };

  const switchMode = (targetMode) => {
    if (targetMode === mode) return;
    if (targetMode === 'IPv6') {
      applyPreset('ipv6');
    } else {
      applyPreset('office');
    }
  };

  const computed = useMemo(() => {
    try {
      if (mode === 'IPv4') {
        const results = calculateIPv4(baseNetwork, Number(basePrefix), requests);
        const utilization = analyzeIPv4Utilization(baseNetwork, Number(basePrefix), results);
        const baseCidr = `${baseNetwork.trim()}/${basePrefix}`;
        return {
          error: null,
          results,
          utilization,
          exports: {
            cisco: exportCiscoIosIPv4(baseCidr, results),
            markdown: exportMarkdownIPv4(baseCidr, results),
            csv: exportCsvIPv4(results)
          }
        };
      }
      const results = calculateIPv6(baseNetwork, Number(basePrefix), requests);
      const baseCidr = `${baseNetwork.trim()}/${basePrefix}`;
      return {
        error: null,
        results,
        utilization: null,
        exports: {
          cisco: exportCiscoIosIPv6(baseCidr, results),
          markdown: exportMarkdownIPv6(baseCidr, results),
          csv: ''
        }
      };
    } catch (err) {
      return { error: err.message, results: [], utilization: null, exports: { cisco: '', markdown: '', csv: '' } };
    }
  }, [mode, baseNetwork, basePrefix, requests]);

  const activeExportText = computed.exports[exportTab] || computed.exports.cisco;

  const handleCopy = async () => {
    if (!activeExportText) return;
    try {
      await navigator.clipboard.writeText(activeExportText);
      setCopiedMsg('Copiado al portapapeles.');
    } catch {
      setCopiedMsg('Usa el botón Descargar si el navegador bloquea el portapapeles.');
    }
  };

  const handleDownload = () => {
    if (!activeExportText) return;
    const ext = exportTab === 'cisco' ? 'txt' : exportTab === 'csv' ? 'csv' : 'md';
    const blob = new Blob([activeExportText], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `vlsm_${mode.toLowerCase()}.${ext}`;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="container">
      <div className="card" style={{ marginBottom: 18 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
          <div>
            <span className={`badge ${mode === 'IPv6' ? 'v6' : ''}`}>
              <Network size={13} /> VLSM Studio v2.0 · Motor Real RFC 3021 + IPv6 128-bit
            </span>
            <h1 style={{ margin: '8px 0 4px', fontSize: 28 }}>Calculadora VLSM & Generador Cisco IOS</h1>
            <p className="muted" style={{ margin: 0, fontSize: 13 }}>
              Planificación de subredes sin solapamientos en tiempo real, mapa visual de bloques CIDR libres y scripts listos para Cisco Packet Tracer / IOS.
            </p>
          </div>
          <div style={{ display: 'flex', gap: 8 }}>
            <button type="button" className={`btn ${mode === 'IPv4' ? 'btn-v4' : ''}`} onClick={() => switchMode('IPv4')}>
              IPv4 (32-bit)
            </button>
            <button type="button" className={`btn ${mode === 'IPv6' ? 'btn-v6' : ''}`} onClick={() => switchMode('IPv6')}>
              IPv6 (128-bit)
            </button>
          </div>
        </div>

        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginTop: 14 }}>
          <span className="muted" style={{ fontSize: 12, alignSelf: 'center' }}><Sparkles size={13} /> Topologías ejemplo:</span>
          {Object.entries(PRESETS).map(([k, p]) => (
            <button key={k} type="button" className="btn" onClick={() => applyPreset(k)}>{p.label}</button>
          ))}
        </div>
      </div>

      <div className="grid grid-2" style={{ marginBottom: 18, alignItems: 'start' }}>
        <div className="card">
          <h2 style={{ marginTop: 0 }}>1. Red Base & Subredes Solicitadas</h2>
          <div style={{ display: 'grid', gridTemplateColumns: '2fr 1fr', gap: 10, marginBottom: 14 }}>
            <div>
              <label className="muted" style={{ fontSize: 12 }}>Dirección Base ({mode})</label>
              <input className="input mono" value={baseNetwork} onChange={(e) => setBaseNetwork(e.target.value)} />
            </div>
            <div>
              <label className="muted" style={{ fontSize: 12 }}>Prefijo CIDR (/)</label>
              <input
                className="input mono"
                type="number"
                min={0}
                max={mode === 'IPv4' ? 32 : 128}
                value={basePrefix}
                onChange={(e) => setBasePrefix(Number(e.target.value))}
              />
            </div>
          </div>

          <div className="grid" style={{ gap: 10 }}>
            {requests.map((r, idx) => (
              <div key={r.id} style={{ display: 'grid', gridTemplateColumns: '1.6fr 1fr auto auto', gap: 8, alignItems: 'center' }}>
                <input
                  className="input"
                  placeholder="Nombre VLAN / Subred"
                  value={r.name}
                  onChange={(e) =>
                    setRequests((prev) => prev.map((x, i) => (i === idx ? { ...x, name: e.target.value } : x)))
                  }
                />
                <input
                  className="input mono"
                  type="number"
                  min={1}
                  value={r.hostsRequired}
                  onChange={(e) =>
                    setRequests((prev) => prev.map((x, i) => (i === idx ? { ...x, hostsRequired: e.target.value } : x)))
                  }
                />
                <label style={{ fontSize: 12, display: 'flex', alignItems: 'center', gap: 4, whiteSpace: 'nowrap' }} title="Usar prefijo /31 (IPv4) o /127 (IPv6) para enlaces de 2 direcciones">
                  <input
                    type="checkbox"
                    checked={Boolean(r.forceP2P31)}
                    onChange={(e) =>
                      setRequests((prev) => prev.map((x, i) => (i === idx ? { ...x, forceP2P31: e.target.checked } : x)))
                    }
                  />
                  P2P
                </label>
                <button
                  type="button"
                  className="btn"
                  style={{ padding: 8 }}
                  disabled={requests.length <= 1}
                  onClick={() => setRequests((prev) => prev.filter((_, i) => i !== idx))}
                >
                  <Trash2 size={14} />
                </button>
              </div>
            ))}
          </div>

          <button
            type="button"
            className="btn"
            style={{ marginTop: 12 }}
            onClick={() =>
              setRequests((prev) => [...prev, { id: Date.now(), name: `Subred ${prev.length + 1}`, hostsRequired: 14, forceP2P31: false }])
            }
          >
            <Plus size={14} /> Agregar Subred
          </button>
        </div>

        {/* Mapa visual CIDR + Exportador Cisco IOS */}
        <div className="card">
          <h2 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Terminal size={18} color="#38bdf8" /> 2. Utilización CIDR & Scripts Exportables
          </h2>

          {computed.error ? (
            <div className="alert-err">{computed.error}</div>
          ) : (
            <>
              {computed.utilization && (
                <div style={{ marginBottom: 14 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13, marginBottom: 6 }}>
                    <span>
                      Uso del bloque: <strong>{computed.utilization.utilizationPercent}%</strong> ({computed.utilization.allocatedAddresses} / {computed.utilization.totalBlockAddresses} IPs)
                    </span>
                    <span className="badge ok">{computed.utilization.freeAddresses} IPs libres</span>
                  </div>

                  <div className="cidr-bar">
                    {computed.results.map((s, i) => {
                      const pct = (s.blockSize / computed.utilization.totalBlockAddresses) * 100;
                      return (
                        <div
                          key={s.networkAddress}
                          title={`${s.name} (/${s.prefix}): ${s.blockSize} IPs`}
                          style={{
                            width: `${pct}%`,
                            background: SEGMENT_COLORS[i % SEGMENT_COLORS.length],
                            borderRight: '1px solid #070b14'
                          }}
                        />
                      );
                    })}
                  </div>

                  {computed.utilization.freeCidrBlocks.length > 0 && (
                    <div style={{ marginTop: 8, display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
                      <span className="muted" style={{ fontSize: 12 }}>Bloques libres disponibles:</span>
                      {computed.utilization.freeCidrBlocks.map((b) => (
                        <span key={b} className="badge mono">{b}</span>
                      ))}
                    </div>
                  )}
                </div>
              )}

              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8, marginBottom: 10 }}>
                <div style={{ display: 'flex', gap: 6 }}>
                  <button type="button" className={`btn ${exportTab === 'cisco' ? 'btn-v4' : ''}`} onClick={() => setExportTab('cisco')}>
                    Cisco IOS CLI
                  </button>
                  <button type="button" className={`btn ${exportTab === 'markdown' ? 'btn-v4' : ''}`} onClick={() => setExportTab('markdown')}>
                    Markdown
                  </button>
                  {mode === 'IPv4' && (
                    <button type="button" className={`btn ${exportTab === 'csv' ? 'btn-v4' : ''}`} onClick={() => setExportTab('csv')}>
                      CSV
                    </button>
                  )}
                </div>
                <div style={{ display: 'flex', gap: 6 }}>
                  <button type="button" className="btn" onClick={handleCopy}><Copy size={14} /> Copiar</button>
                  <button type="button" className="btn" onClick={handleDownload}><Download size={14} /> Descargar</button>
                </div>
              </div>
              {copiedMsg && <div className="muted" style={{ fontSize: 12, marginBottom: 6 }}>{copiedMsg}</div>}
              <pre className="pre-code" style={{ maxHeight: 260 }}>{activeExportText}</pre>
            </>
          )}
        </div>
      </div>

      {!computed.error && (
        <div className="card">
          <h2 style={{ marginTop: 0 }}>3. Tabla de Direccionamiento ({mode})</h2>
          <div style={{ overflowX: 'auto' }}>
            {mode === 'IPv4' ? (
              <table className="table">
                <thead>
                  <tr><th>Subred</th><th>Prefijo</th><th>Máscara</th><th>Wildcard</th><th>Dirección Red</th><th>Rango Usable</th><th>Broadcast</th><th>Req / Disp</th></tr>
                </thead>
                <tbody>
                  {computed.results.map((s) => (
                    <tr key={s.networkAddress}>
                      <td><strong>{s.name}</strong></td>
                      <td className="mono">/{s.prefix}</td>
                      <td className="mono">{s.mask}</td>
                      <td className="mono muted">{s.wildcard}</td>
                      <td className="mono"><strong>{s.networkAddress}</strong></td>
                      <td className="mono">{s.firstUsable} – {s.lastUsable}</td>
                      <td className="mono">{s.broadcastAddress}</td>
                      <td className="mono">{s.hostsRequired} / {s.hostsAvailable}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            ) : (
              <table className="table">
                <thead>
                  <tr><th>Subred</th><th>Prefijo</th><th>Red IPv6</th><th>Primera Referencia</th><th>Última Referencia</th><th>Asignación</th></tr>
                </thead>
                <tbody>
                  {computed.results.map((s) => (
                    <tr key={s.networkAddress}>
                      <td><strong>{s.name}</strong></td>
                      <td className="mono">/{s.prefix}</td>
                      <td className="mono"><strong>{s.networkAddress}</strong></td>
                      <td className="mono">{s.firstUsableReference}</td>
                      <td className="mono">{s.lastAddressReference}</td>
                      <td><span className="badge v6">{s.assignmentType}</span></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
