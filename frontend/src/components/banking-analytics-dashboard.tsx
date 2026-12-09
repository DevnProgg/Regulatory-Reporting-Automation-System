import { useEffect, useMemo, useState } from 'react';
import { AlertCircle, CheckCircle2, Download, Play, RefreshCw, ShieldAlert } from 'lucide-react';
import { Bar, BarChart, CartesianGrid, Cell, Line, LineChart, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';

type Metric = { value: number | string; unit: string };
type DashboardPayload = {
  snapshotId?: number;
  snapshotDate?: string;
  calculationType?: string;
  status?: string;
  calculatedAt?: string;
  snapshotCount?: number;
  message?: string;
  metrics: Record<string, Metric>;
};
type Snapshot = { snapshotId: number; snapshotDate: string; calculationType: string; status: string; createdAt?: string; calculatedAt?: string };

const API = import.meta.env.VITE_API_URL || '/api/regulatory';
const ENGINE = import.meta.env.VITE_ENGINE_URL || '/api/engine';

const money = (v: unknown) => {
  const n = Number(v ?? 0);
  return `M ${n.toLocaleString('en-LS', { maximumFractionDigits: 2 })}`; // LSL (Maloti)
};
const pct = (v: unknown) => `${Number(v ?? 0).toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}%`;
const num = (v: unknown) => Number(v ?? 0);

function metric(metrics: Record<string, Metric>, code: string) {
  return metrics[code]?.value ?? 0;
}

function downloadBlob(name: string, content: string, type: string) {
  const blob = new Blob([content], { type });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = name;
  a.click();
  URL.revokeObjectURL(url);
}

export default function Dashboard() {
  const [data, setData] = useState<DashboardPayload | null>(null);
  const [snapshots, setSnapshots] = useState<Snapshot[]>([]);
  const [loading, setLoading] = useState(true);
  const [running, setRunning] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [date, setDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [type, setType] = useState<'BI_WEEKLY' | 'MONTHLY' | 'ANNUAL'>('MONTHLY');

  async function load() {
    setLoading(true);
    setError(null);
    try {
      const [dRes, sRes] = await Promise.all([
        fetch(`${API}/dashboard`),
        fetch(`${API}/snapshots`),
      ]);
      if (!dRes.ok) throw new Error(`Dashboard request failed (${dRes.status})`);
      if (!sRes.ok) throw new Error(`Snapshots request failed (${sRes.status})`);
      setData(await dRes.json());
      setSnapshots(await sRes.json());
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load data');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { load(); }, []);

  async function runCalculation() {
    setRunning(true);
    setError(null);
    try {
      const res = await fetch(`${API}/calculate`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ snapshotDate: date, calculationType: type, initiatedBy: 'dashboard' }),
      });
      const body = await res.json().catch(() => ({}));
      if (!res.ok || body.status === 'ERROR') throw new Error(body.message || `Calculation failed (${res.status})`);
      // Poll a few times for the batch to finish.
      for (let i = 0; i < 8; i++) {
        await new Promise(r => setTimeout(r, 2000));
        await load();
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to trigger calculation');
    } finally {
      setRunning(false);
    }
  }

  const metrics = data?.metrics || {};
  const car = num(metric(metrics, 'CAR'));
  const cet1 = num(metric(metrics, 'CET1_RATIO'));
  const tier1 = num(metric(metrics, 'TIER1_RATIO'));
  const lcr = num(metric(metrics, 'LCR'));
  const nplRatio = num(metric(metrics, 'NPL_RATIO'));
  const nplAmount = num(metric(metrics, 'NPL_AMOUNT'));
  const totalLoans = num(metric(metrics, 'TOTAL_LOANS'));
  const totalRwa = num(metric(metrics, 'TOTAL_RWA'));
  const totalCapital = num(metric(metrics, 'TOTAL_CAPITAL'));
  const ecl = num(metric(metrics, 'TOTAL_ECL'));
  const coverage = num(metric(metrics, 'NPL_COVERAGE_RATIO'));
  const hqla = num(metric(metrics, 'HQLA_TOTAL'));
  const netOutflows = num(metric(metrics, 'NET_CASH_OUTFLOWS'));

  const compliance = [
    { name: 'CAR', value: car, minimum: 15, pass: car >= 15 },
    { name: 'Tier 1', value: tier1, minimum: 10, pass: tier1 >= 10 },
    { name: 'CET1', value: cet1, minimum: 8, pass: cet1 >= 8 },
    { name: 'LCR', value: lcr, minimum: 100, pass: lcr >= 100 },
  ];

  const nplBreakdown = [
    { name: 'Substandard', value: num(metric(metrics, 'SUBSTANDARD_AMOUNT')) },
    { name: 'Doubtful', value: num(metric(metrics, 'DOUBTFUL_AMOUNT')) },
    { name: 'Loss', value: num(metric(metrics, 'LOSS_AMOUNT')) },
    { name: 'Performing', value: Math.max(totalLoans - nplAmount, 0) },
  ];
  const colors = ['#b45309', '#dc2626', '#7f1d1d', '#0f766e'];

  const capitalStack = [
    { name: 'CET1', value: num(metric(metrics, 'CET1_CAPITAL')) },
    { name: 'Tier 1 extra', value: Math.max(num(metric(metrics, 'TIER1_CAPITAL')) - num(metric(metrics, 'CET1_CAPITAL')), 0) },
    { name: 'Tier 2', value: Math.max(totalCapital - num(metric(metrics, 'TIER1_CAPITAL')), 0) },
  ];

  const reportRows = useMemo(() => ([
    ['Snapshot ID', data?.snapshotId ?? ''],
    ['Snapshot Date', data?.snapshotDate ?? ''],
    ['Calculation Type', data?.calculationType ?? ''],
    ['Status', data?.status ?? ''],
    ['Total Loans (LSL)', totalLoans.toFixed(2)],
    ['Total RWA (LSL)', totalRwa.toFixed(2)],
    ['Total Capital (LSL)', totalCapital.toFixed(2)],
    ['CAR (%)', car.toFixed(2)],
    ['CET1 Ratio (%)', cet1.toFixed(2)],
    ['Tier 1 Ratio (%)', tier1.toFixed(2)],
    ['LCR (%)', lcr.toFixed(2)],
    ['HQLA (LSL)', hqla.toFixed(2)],
    ['Net Cash Outflows 30d (LSL)', netOutflows.toFixed(2)],
    ['NPL Ratio (%)', nplRatio.toFixed(2)],
    ['NPL Amount (LSL)', nplAmount.toFixed(2)],
    ['Total ECL (LSL)', ecl.toFixed(2)],
    ['NPL Coverage (%)', coverage.toFixed(2)],
  ]), [data, totalLoans, totalRwa, totalCapital, car, cet1, tier1, lcr, hqla, netOutflows, nplRatio, nplAmount, ecl, coverage]);

  function exportCsv() {
    const header = 'metric,value\n';
    const body = reportRows.map(r => `"${r[0]}","${r[1]}"`).join('\n');
    downloadBlob(`cbl-regulatory-report-${data?.snapshotDate ?? 'latest'}.csv`, header + body, 'text/csv;charset=utf-8');
  }

  function exportXml() {
    const lines = reportRows.map(([k, v]) => `  <metric name="${String(k).replace(/[^a-zA-Z0-9 ]/g, '')}">${v}</metric>`).join('\n');
    const xml = `<?xml version="1.0" encoding="UTF-8"?>\n<RegulatoryReport jurisdiction="Lesotho" regulator="Central Bank of Lesotho" currency="LSL">\n${lines}\n</RegulatoryReport>`;
    downloadBlob(`cbl-regulatory-report-${data?.snapshotDate ?? 'latest'}.xml`, xml, 'application/xml');
  }

  function exportPdf() {
    // Browser print gives a real PDF without adding a heavy dependency.
    window.print();
  }

  const hasData = !!data?.snapshotId;

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b bg-white">
        <div className="mx-auto max-w-7xl px-6 py-5 flex flex-wrap items-center justify-between gap-4">
          <div>
            <p className="text-xs font-semibold tracking-wide text-teal-800 uppercase">Lesotho Banking Supervision</p>
            <h1 className="text-2xl font-bold">Regulatory Reporting Automation System</h1>
            <p className="text-sm text-slate-600 mt-1">Basel III / CBL-aligned capital, liquidity, credit quality and IFRS 9 provisioning (LSL).</p>
          </div>
          <div className="flex items-center gap-2">
            <button onClick={load} className="inline-flex items-center gap-2 rounded-md border px-3 py-2 text-sm hover:bg-slate-50">
              <RefreshCw size={16} /> Refresh
            </button>
            <button onClick={exportCsv} className="inline-flex items-center gap-2 rounded-md border px-3 py-2 text-sm hover:bg-slate-50"><Download size={16} />CSV</button>
            <button onClick={exportXml} className="inline-flex items-center gap-2 rounded-md border px-3 py-2 text-sm hover:bg-slate-50"><Download size={16} />XML</button>
            <button onClick={exportPdf} className="inline-flex items-center gap-2 rounded-md bg-teal-800 px-3 py-2 text-sm font-medium text-white hover:bg-teal-900"><Download size={16} />PDF</button>
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-7xl px-6 py-6 space-y-6">
        <section className="rounded-lg border bg-white p-4 flex flex-wrap items-end gap-4">
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Snapshot date</label>
            <input type="date" value={date} onChange={e => setDate(e.target.value)} className="rounded-md border px-3 py-2 text-sm" />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Calculation type</label>
            <select value={type} onChange={e => setType(e.target.value as typeof type)} className="rounded-md border px-3 py-2 text-sm">
              <option value="BI_WEEKLY">Bi-weekly</option>
              <option value="MONTHLY">Monthly</option>
              <option value="ANNUAL">Annual</option>
            </select>
          </div>
          <button onClick={runCalculation} disabled={running} className="inline-flex items-center gap-2 rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-60">
            <Play size={16} /> {running ? 'Running calculation…' : 'Run calculation'}
          </button>
          <div className="ml-auto text-sm text-slate-600">
            {hasData ? (
              <span>Latest snapshot: <span className="font-medium text-slate-900">#{data?.snapshotId}</span> · {data?.snapshotDate} · {data?.calculationType} · <span className="font-medium">{data?.status}</span></span>
            ) : <span>No calculated snapshot yet.</span>}
          </div>
        </section>

        {error && (
          <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800 flex items-center gap-2">
            <AlertCircle size={16} /> {error}
            <span className="text-red-600 ml-2">Check that Core API ({API}) and Calculation Engine ({ENGINE}) are running.</span>
          </div>
        )}

        {loading && <div className="text-sm text-slate-600">Loading dashboard…</div>}

        <section className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-4 gap-4">
          <Card title="Capital Adequacy (CAR)" value={pct(car)} subtitle="CBL minimum: 15.00%" ok={car >= 15} />
          <Card title="Liquidity Coverage (LCR)" value={pct(lcr)} subtitle="CBL minimum: 100.00%" ok={lcr >= 100} />
          <Card title="NPL Ratio" value={pct(nplRatio)} subtitle={`${money(nplAmount)} non-performing`} ok={nplRatio <= 5} warn={nplRatio > 5} />
          <Card title="Expected Credit Loss" value={money(ecl)} subtitle={`Coverage: ${pct(coverage)}`} ok={coverage >= 100} warn={coverage < 100 && coverage > 0} />
        </section>

        <section className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div className="rounded-lg border bg-white p-5 lg:col-span-2">
            <h2 className="font-semibold mb-1">Capital & liquidity vs CBL minimums</h2>
            <p className="text-xs text-slate-500 mb-4">Ratios (%) compared to Central Bank of Lesotho minimum thresholds.</p>
            <div className="h-72">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={compliance} margin={{ left: 10, right: 10, top: 10, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                  <XAxis dataKey="name" tick={{ fontSize: 12 }} />
                  <YAxis tick={{ fontSize: 12 }} />
                  <Tooltip formatter={(v) => `${Number(v ?? 0).toFixed(2)}%`} />
                  <Bar dataKey="value" name="Actual" fill="#0f766e" radius={[4,4,0,0]} />
                  <Bar dataKey="minimum" name="CBL minimum" fill="#cbd5e1" radius={[4,4,0,0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>

          <div className="rounded-lg border bg-white p-5">
            <h2 className="font-semibold mb-1">Loan portfolio quality</h2>
            <p className="text-xs text-slate-500 mb-4">Exposure by classification (LSL).</p>
            <div className="h-56">
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie data={nplBreakdown} dataKey="value" nameKey="name" innerRadius={50} outerRadius={80} paddingAngle={2}>
                    {nplBreakdown.map((_, i) => <Cell key={i} fill={colors[i]} />)}
                  </Pie>
                  <Tooltip formatter={(v) => money(v)} />
                </PieChart>
              </ResponsiveContainer>
            </div>
            <div className="space-y-1 text-xs">
              {nplBreakdown.map((r, i) => (
                <div key={r.name} className="flex items-center justify-between">
                  <span className="flex items-center gap-2"><span className="inline-block h-2.5 w-2.5 rounded-full" style={{ background: colors[i] }} />{r.name}</span>
                  <span className="text-slate-600">{money(r.value)}</span>
                </div>
              ))}
            </div>
          </div>
        </section>

        <section className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <div className="rounded-lg border bg-white p-5">
            <h2 className="font-semibold mb-1">Capital structure</h2>
            <p className="text-xs text-slate-500 mb-4">Composition of qualifying capital (LSL). Total RWA: {money(totalRwa)}.</p>
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={capitalStack} layout="vertical" margin={{ left: 20, right: 20 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                  <XAxis type="number" tickFormatter={(v) => `${(v/1_000_000).toFixed(0)}m`} />
                  <YAxis type="category" dataKey="name" tick={{ fontSize: 12 }} width={80} />
                  <Tooltip formatter={(v) => money(v)} />
                  <Bar dataKey="value" fill="#1e3a5f" radius={[0,4,4,0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>

          <div className="rounded-lg border bg-white p-5">
            <h2 className="font-semibold mb-1">Liquidity position</h2>
            <p className="text-xs text-slate-500 mb-4">HQLA against 30-day net cash outflows (LSL).</p>
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <LineChart data={[
                  { name: 'HQLA', amount: hqla },
                  { name: 'Net outflows (30d)', amount: netOutflows },
                  { name: 'Liquidity buffer', amount: Math.max(hqla - netOutflows, 0) },
                ]}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                  <XAxis dataKey="name" tick={{ fontSize: 12 }} />
                  <YAxis tickFormatter={(v) => `${(v/1_000_000).toFixed(0)}m`} />
                  <Tooltip formatter={(v) => money(v)} />
                  <Line type="monotone" dataKey="amount" stroke="#0f766e" strokeWidth={2} dot={{ r: 4 }} />
                </LineChart>
              </ResponsiveContainer>
            </div>
          </div>
        </section>

        <section className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <div className="rounded-lg border bg-white p-5">
            <h2 className="font-semibold mb-4">CBL compliance summary</h2>
            <div className="space-y-3">
              {compliance.map(item => (
                <div key={item.name} className="flex items-center justify-between border-b pb-2 last:border-0">
                  <div className="flex items-center gap-2">
                    {item.pass ? <CheckCircle2 size={16} className="text-teal-700" /> : <ShieldAlert size={16} className="text-red-600" />}
                    <span className="text-sm">{item.name}</span>
                  </div>
                  <div className="text-sm">
                    <span className={item.pass ? 'text-teal-800 font-medium' : 'text-red-700 font-medium'}>{pct(item.value)}</span>
                    <span className="text-slate-500"> / min {pct(item.minimum)}</span>
                  </div>
                </div>
              ))}
              <div className="text-xs text-slate-500 pt-2">
                Context: Lesotho CBL minimums (CAR 15%, Tier 1 10%, CET1 8%, LCR 100%). Currency: LSL (Maloti).
              </div>
            </div>
          </div>

          <div className="rounded-lg border bg-white p-5">
            <h2 className="font-semibold mb-4">Recent snapshots</h2>
            <div className="overflow-auto">
              <table className="w-full text-sm">
                <thead className="text-left text-slate-500 border-b">
                  <tr><th className="py-2 pr-3">ID</th><th className="py-2 pr-3">Date</th><th className="py-2 pr-3">Type</th><th className="py-2">Status</th></tr>
                </thead>
                <tbody>
                  {snapshots.slice(0, 8).map(s => (
                    <tr key={s.snapshotId} className="border-b last:border-0">
                      <td className="py-2 pr-3 font-medium">#{s.snapshotId}</td>
                      <td className="py-2 pr-3">{s.snapshotDate}</td>
                      <td className="py-2 pr-3">{s.calculationType}</td>
                      <td className="py-2"><StatusBadge status={s.status} /></td>
                    </tr>
                  ))}
                  {snapshots.length === 0 && <tr><td className="py-3 text-slate-500" colSpan={4}>No snapshots yet. Run the simulator, then run a calculation.</td></tr>}
                </tbody>
              </table>
            </div>
          </div>
        </section>

        <footer className="text-xs text-slate-500 pb-4">
          Core API: <code>{API}</code> · Engine: <code>{ENGINE}</code> · Reports export: CSV/XML/PDF (print). Built for Lesotho banking regulatory reporting.
        </footer>
      </main>
    </div>
  );
}

function Card({ title, value, subtitle, ok, warn }: { title: string; value: string; subtitle: string; ok?: boolean; warn?: boolean }) {
  const tone = ok ? 'text-teal-800' : warn ? 'text-amber-700' : 'text-slate-900';
  return (
    <div className="rounded-lg border bg-white p-5">
      <p className="text-sm text-slate-600">{title}</p>
      <p className={`mt-2 text-2xl font-bold ${tone}`}>{value}</p>
      <p className="mt-1 text-xs text-slate-500">{subtitle}</p>
    </div>
  );
}

function StatusBadge({ status }: { status: string }) {
  const styles: Record<string, string> = {
    DRAFT: 'bg-slate-100 text-slate-700',
    VALIDATED: 'bg-blue-100 text-blue-800',
    CALCULATED: 'bg-teal-100 text-teal-800',
    APPROVED: 'bg-green-100 text-green-800',
    FAILED: 'bg-red-100 text-red-800',
  };
  return <span className={`inline-flex rounded-full px-2 py-0.5 text-xs font-medium ${styles[status] || 'bg-slate-100 text-slate-700'}`}>{status}</span>;
}
