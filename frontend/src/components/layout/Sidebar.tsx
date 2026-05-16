import { NavLink } from 'react-router-dom';

const navItems = [
  { to: '/',                label: 'Dashboard' },
  { to: '/beliefs',         label: 'Beliefs' },
  { to: '/propagation',     label: 'Propagation' },
  { to: '/news',            label: 'News' },
  { to: '/events',          label: 'Events' },
  { to: '/contradictions',  label: 'Contradictions' },
];

export default function Sidebar() {
  return (
    <nav className="w-56 shrink-0 bg-card border-r border-border p-4 flex flex-col">
      <div className="mb-6">
        <div className="text-lg font-bold text-slate-100">Agentic Trading</div>
        <div className="text-xs text-slate-400">recursive cognition</div>
      </div>
      <ul className="space-y-1">
        {navItems.map(item => (
          <li key={item.to}>
            <NavLink
              to={item.to}
              className={({ isActive }) =>
                `block px-3 py-2 rounded text-sm transition ${
                  isActive ? 'bg-slate-700 text-white' : 'text-slate-300 hover:bg-slate-800'
                }`
              }
            >
              {item.label}
            </NavLink>
          </li>
        ))}
      </ul>
    </nav>
  );
}
