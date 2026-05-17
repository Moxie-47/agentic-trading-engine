import { NavLink } from 'react-router-dom';

const sections = [
  {
    label: 'trading',
    items: [
      { to: '/trading',         label: 'Trading Analysis' },
    ],
  },
  {
    label: 'overview',
    items: [
      { to: '/',                label: 'Dashboard' },
      { to: '/heatmap',         label: 'Heatmap' },
      { to: '/beliefs',         label: 'Ticker Beliefs' },
    ],
  },
  {
    label: 'cognition',
    items: [
      { to: '/propagation',     label: 'Propagation' },
      { to: '/causality',       label: 'Causality' },
      { to: '/agents',          label: 'Agents' },
      { to: '/contradictions',  label: 'Contradictions' },
    ],
  },
  {
    label: 'intel',
    items: [
      { to: '/news',            label: 'News' },
      { to: '/search',          label: 'Search Sessions' },
      { to: '/events',          label: 'Event Stream' },
    ],
  },
  {
    label: 'debug',
    items: [
      { to: '/replay',          label: 'Replay' },
      { to: '/audit',           label: 'Mutation Audit' },
    ],
  },
  {
    label: 'admin',
    items: [
      { to: '/zerodha/login',   label: 'Kite Session' },
    ],
  },
];

export default function Sidebar() {
  return (
    <nav className="w-56 shrink-0 bg-card border-r border-border p-4 flex flex-col overflow-y-auto">
      <div className="mb-6">
        <div className="text-lg font-bold text-slate-100">Agentic Trading</div>
        <div className="text-xs text-slate-400">recursive cognition</div>
      </div>
      {sections.map(section => (
        <div key={section.label} className="mb-4">
          <div className="text-[10px] uppercase tracking-wider text-slate-500 mb-1">{section.label}</div>
          <ul className="space-y-1">
            {section.items.map(item => (
              <li key={item.to}>
                <NavLink to={item.to}
                  className={({ isActive }) =>
                    `block px-3 py-1.5 rounded text-sm transition ${
                      isActive ? 'bg-slate-700 text-white' : 'text-slate-300 hover:bg-slate-800'
                    }`
                  }>
                  {item.label}
                </NavLink>
              </li>
            ))}
          </ul>
        </div>
      ))}
    </nav>
  );
}
