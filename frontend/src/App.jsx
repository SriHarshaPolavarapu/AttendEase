
import { useEffect, useMemo, useState } from 'react'
import {
  getPaysheets,
  getPaysheetItems,
  getWorkers,
  createWorker,
  getContractors,
  createContractor,
  getAttendance,
  getPunches,
  createPunch,
  getToken,
  getCurrentUser,
  login,
  logout,
  registerAdmin
} from './services/api'
import './App.css'

const navigation = [
  { name: 'Dashboard', icon: '▦', group: 'OVERVIEW' },
  { name: 'Workers', icon: '♙', group: 'MANAGEMENT' },
  { name: 'Contractors', icon: '▣', group: 'MANAGEMENT' },
  { name: 'Admin Accounts', icon: '♙', group: 'MANAGEMENT' },
  { name: 'Attendance', icon: '◷', group: 'MANAGEMENT' },
  { name: 'Punch Records', icon: '⇄', group: 'MANAGEMENT' },
  { name: 'Paysheets', icon: '▤', group: 'FINANCE' },
  { name: 'Adjustments', icon: '±', group: 'FINANCE' }
]

const money = value =>
  `₹ ${Number(value || 0).toLocaleString('en-IN')}`

const minutes = value => {
  const total = Number(value || 0)
  return `${Math.floor(total / 60)}h ${total % 60}m`
}

const formatDate = value => {
  if (!value) return '—'

  return new Date(`${value}T00:00:00`).toLocaleDateString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric'
  })
}

const formatDateTime = value => {
  if (!value) return '—'

  const date = new Date(value)

  if (Number.isNaN(date.getTime())) return '—'

  return date.toLocaleString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    hour12: true
  })
}

const formatStatus = status => ({
  FULL_DAY: 'Full Day',
  HALF_DAY: 'Half Day',
  ABSENT: 'Absent',
  INCOMPLETE: 'Incomplete',
  DRAFT: 'Draft',
  APPROVED: 'Approved',
  PAID: 'Paid'
}[status] || status || 'Unknown')

const statusClass = status =>
  String(status || '').toLowerCase().replaceAll('_', '-')

function App() {
  const [token, setToken] = useState(() => getToken())
  const [currentUser, setCurrentUser] = useState(() => getCurrentUser())

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [loginLoading, setLoginLoading] = useState(false)
  const [loginError, setLoginError] = useState('')

  const [adminFullName, setAdminFullName] = useState('')
  const [adminEmail, setAdminEmail] = useState('')
  const [adminPassword, setAdminPassword] = useState('')
  const [adminConfirmPassword, setAdminConfirmPassword] = useState('')
  const [adminRegisterLoading, setAdminRegisterLoading] = useState(false)
  const [adminRegisterError, setAdminRegisterError] = useState('')
  const [adminRegisterSuccess, setAdminRegisterSuccess] = useState('')

  const [contractorName, setContractorName] = useState('')
  const [contractorContact, setContractorContact] = useState('')
  const [contractorLoading, setContractorLoading] = useState(false)
  const [contractorError, setContractorError] = useState('')
  const [contractorSuccess, setContractorSuccess] = useState('')

  const [workerFullName, setWorkerFullName] = useState('')
  const [workerCode, setWorkerCode] = useState('')
  const [workerContractorId, setWorkerContractorId] = useState('')
  const [workerSkillLevel, setWorkerSkillLevel] = useState('UNSKILLED')
  const [workerActive, setWorkerActive] = useState(true)
  const [workerLoading, setWorkerLoading] = useState(false)
  const [workerError, setWorkerError] = useState('')
  const [workerSuccess, setWorkerSuccess] = useState('')

  const [workers, setWorkers] = useState([])
  const [contractors, setContractors] = useState([])
  const [attendance, setAttendance] = useState([])
  const [paysheets, setPaysheets] = useState([])
  const [punches, setPunches] = useState([])

  const [loading, setLoading] = useState(true)
  const [punchLoading, setPunchLoading] = useState(false)
  const [punchError, setPunchError] = useState('')
  const [error, setError] = useState('')

  const [activePage, setActivePage] = useState('Dashboard')
  const [theme, setTheme] = useState(
    () => localStorage.getItem('attendease-theme') || 'system'
  )
  const [sidebarOpen, setSidebarOpen] = useState(false)
  const [search, setSearch] = useState('')

  const [selectedPaysheet, setSelectedPaysheet] = useState(null)
  const [paysheetItems, setPaysheetItems] = useState([])
  const [detailsLoading, setDetailsLoading] = useState(false)
  const [detailsError, setDetailsError] = useState('')

  useEffect(() => {
    const media = window.matchMedia('(prefers-color-scheme: dark)')

    const applyTheme = () => {
      const resolved = theme === 'system'
        ? (media.matches ? 'dark' : 'light')
        : theme

      document.documentElement.setAttribute('data-theme', resolved)
      localStorage.setItem('attendease-theme', theme)
    }

    applyTheme()

    if (theme === 'system') {
      media.addEventListener('change', applyTheme)
      return () => media.removeEventListener('change', applyTheme)
    }
  }, [theme])

  // Load each API independently so one failure does not block other pages.
  useEffect(() => {
    if (!token || !currentUser) {
      setLoading(false)
      return
    }

    let cancelled = false

    const loadData = async () => {
      setLoading(true)
      setError('')

      const results = await Promise.allSettled([
        getWorkers(),
        getAttendance(),
        getPaysheets(),
        getContractors(),
        getPunches()
      ])

      if (cancelled) return

      const [
        workerResult,
        attendanceResult,
        paysheetResult,
        contractorResult,
        punchResult
      ] = results

      const errors = []

      if (workerResult.status === 'fulfilled') {
        const data = Array.isArray(workerResult.value)
          ? workerResult.value
          : []

        setWorkers(data.filter(
          w => !w.fullName?.startsWith('Concurrency Test')
        ))
      } else {
        errors.push(`Workers: ${workerResult.reason.message}`)
      }

      if (attendanceResult.status === 'fulfilled') {
        const data = Array.isArray(attendanceResult.value)
          ? attendanceResult.value
          : []

        setAttendance(data.filter(
          a => !a.workerName?.startsWith('Concurrency Test')
        ))
      } else {
        errors.push(`Attendance: ${attendanceResult.reason.message}`)
      }

      if (paysheetResult.status === 'fulfilled') {
        const data = Array.isArray(paysheetResult.value)
          ? paysheetResult.value
          : []

        setPaysheets(data.filter(
          p => !p.contractorName?.startsWith('Concurrency Test')
        ))
      } else {
        errors.push(`Paysheets: ${paysheetResult.reason.message}`)
      }

      if (contractorResult.status === 'fulfilled') {
        const data = Array.isArray(contractorResult.value)
          ? contractorResult.value
          : []

        setContractors(data.filter(
          c => !c.name?.startsWith('Concurrency Test')
        ))
      } else {
        errors.push(`Contractors: ${contractorResult.reason.message}`)
      }

      if (punchResult.status === 'fulfilled') {
        const data = Array.isArray(punchResult.value)
          ? punchResult.value
          : []

        setPunches(data)
      } else {
        errors.push(`Punch Records: ${punchResult.reason.message}`)
      }

      const authError = results.find(result =>
        result.status === 'rejected' &&
        result.reason?.message?.toLowerCase().includes(
          'session is invalid or expired'
        )
      )

      if (authError) {
        logout()
        setToken(null)
        setCurrentUser(null)
      } else if (errors.length) {
        setError(errors.join(' | '))
      }

      setLoading(false)
    }

    loadData()

    return () => {
      cancelled = true
    }
  }, [token, currentUser])

  const refreshPunches = async () => {
    setPunchLoading(true)
    setPunchError('')

    try {
      const data = await getPunches()
      setPunches(Array.isArray(data) ? data : [])
    } catch (err) {
      setPunchError(err.message || 'Unable to load punch records.')

      if (err.message?.toLowerCase().includes('session is invalid or expired')) {
        handleLogout()
      }
    } finally {
      setPunchLoading(false)
    }
  }

  const handleLogin = async event => {
    event.preventDefault()
    setLoginLoading(true)
    setLoginError('')

    try {
      const data = await login(email, password)

      setCurrentUser(getCurrentUser())
      setToken(data.token)
      setActivePage('Dashboard')
      setEmail('')
      setPassword('')
    } catch (err) {
      setLoginError(err.message || 'Unable to sign in. Please try again.')
    } finally {
      setLoginLoading(false)
    }
  }

  const handleRegisterAdmin = async event => {
    event.preventDefault()

    setAdminRegisterError('')
    setAdminRegisterSuccess('')

    if (adminPassword.length < 8) {
      setAdminRegisterError('Password must contain at least 8 characters.')
      return
    }

    if (adminPassword !== adminConfirmPassword) {
      setAdminRegisterError('Passwords do not match.')
      return
    }

    setAdminRegisterLoading(true)

    try {
      const message = await registerAdmin({
        fullName: adminFullName,
        email: adminEmail,
        password: adminPassword
      })

      setAdminRegisterSuccess(message)
      setAdminFullName('')
      setAdminEmail('')
      setAdminPassword('')
      setAdminConfirmPassword('')
    } catch (err) {
      setAdminRegisterError(err.message || 'Unable to create admin account.')
    } finally {
      setAdminRegisterLoading(false)
    }
  }

  const handleCreateContractor = async event => {
    event.preventDefault()

    setContractorError('')
    setContractorSuccess('')

    const name = contractorName.trim()
    const contactNumber = contractorContact.trim()

    if (!name) {
      setContractorError('Contractor name is required.')
      return
    }

    setContractorLoading(true)

    try {
      const created = await createContractor({
        name,
        contactNumber
      })

      if (!created || !created.id) {
        throw new Error(
          'Contractor response did not contain an ID. Please refresh and check the contractor list.'
        )
      }

      setContractors(previous => [
        ...previous,
        created
      ])

      setContractorName('')
      setContractorContact('')
      setContractorSuccess('Contractor created successfully.')
    } catch (err) {
      setContractorError(
        err.message || 'Unable to create contractor.'
      )
    } finally {
      setContractorLoading(false)
    }
  }

    const handleCreateWorker = async event => {
    event.preventDefault()

    setWorkerError('')
    setWorkerSuccess('')

    const fullName = workerFullName.trim()
    const code = workerCode.trim()

    if (!fullName || !code || !workerContractorId) {
      setWorkerError('Please complete all required fields.')
      return
    }

    setWorkerLoading(true)

    try {
      const created = await createWorker({
        contractor: {
          id: Number(workerContractorId)
        },
        workerCode: code,
        fullName,
        skillLevel: workerSkillLevel,
        active: workerActive
      })

      if (!created || !created.id) {
        throw new Error('Worker was not returned correctly by the server.')
      }

      setWorkers(previous => [...previous, created])

      setWorkerFullName('')
      setWorkerCode('')
      setWorkerContractorId('')
      setWorkerSkillLevel('UNSKILLED')
      setWorkerActive(true)

      setWorkerSuccess('Worker created successfully.')
    } catch (err) {
      setWorkerError(err.message || 'Unable to create worker.')
    } finally {
      setWorkerLoading(false)
    }
  }

  const handleLogout = () => {
    logout()

    setToken(null)
    setCurrentUser(null)
    setWorkers([])
    setContractors([])
    setAttendance([])
    setPaysheets([])
    setPunches([])
    setSelectedPaysheet(null)
    setPaysheetItems([])
    setActivePage('Dashboard')
    setSidebarOpen(false)
    setPassword('')
    setLoginError('')
  }

  const openPage = page => {
    setActivePage(page)
    setSelectedPaysheet(null)
    setSearch('')
    setSidebarOpen(false)

    if (page === 'Contractors') {
      setContractorError('')
      setContractorSuccess('')
    }

    if (page === 'Punch Records') {
      setPunchError('')
    }
  }

  const userName = currentUser?.fullName || 'Administrator'

  const initials = userName
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map(word => word[0])
    .join('')
    .toUpperCase()

  const today = (() => {
    const date = new Date()
    const year = date.getFullYear()
    const month = String(date.getMonth() + 1).padStart(2, '0')
    const day = String(date.getDate()).padStart(2, '0')
    return `${year}-${month}-${day}`
  })()

  const todayRecords = attendance.filter(
    a => a.attendanceDate === today
  )

  const present = todayRecords.filter(a =>
    ['FULL_DAY', 'HALF_DAY'].includes(a.status)
  ).length

  const absent = todayRecords.filter(
    a => a.status === 'ABSENT'
  ).length

  const incomplete = todayRecords.filter(
    a => a.status === 'INCOMPLETE'
  ).length

  const todayWages = todayRecords.reduce(
    (sum, a) => sum + Number(a.totalAmount || 0), 0
  )

  const payableMinutes = todayRecords.reduce(
    (sum, a) => sum + Number(a.payableMinutes || 0), 0
  )

  const activeWorkers = workers.filter(
    w => w.active === true
  ).length

  const draftCount = paysheets.filter(
    p => p.status === 'DRAFT'
  ).length

  const approvedCount = paysheets.filter(
    p => p.status === 'APPROVED'
  ).length

  const paidCount = paysheets.filter(
    p => p.status === 'PAID'
  ).length

  const filteredWorkers = useMemo(() => {
    const query = search.toLowerCase()

    return workers.filter(w =>
      `${w.fullName || ''} ${w.workerCode || ''} ${w.skillLevel || ''}`
        .toLowerCase().includes(query)
    )
  }, [workers, search])

  const filteredContractors = useMemo(() => {
    const query = search.toLowerCase()

    return contractors.filter(c =>
      `${c.name || ''} ${c.id || ''} ${c.contactNumber || ''}`
        .toLowerCase().includes(query)
    )
  }, [contractors, search])

  const filteredAttendance = useMemo(() => {
    const query = search.toLowerCase()

    return attendance.filter(a =>
      `${a.workerName || ''} ${a.workerId || ''} ${a.status || ''} ${a.attendanceDate || ''}`
        .toLowerCase().includes(query)
    )
  }, [attendance, search])

  const filteredPaysheets = useMemo(() => {
    const query = search.toLowerCase()

    return paysheets.filter(p =>
      `${p.id || ''} ${p.contractorName || ''} ${p.status || ''} ${p.attendanceDate || ''}`
        .toLowerCase().includes(query)
    )
  }, [paysheets, search])

  const filteredPunches = useMemo(() => {
    const query = search.toLowerCase().trim()

    return [...punches]
      .filter(punch => {
        const worker = punch.worker || {}

        const searchable = [
          worker.fullName,
          worker.workerCode,
          worker.id,
          punch.id,
          punch.externalPunchId,
          punch.punchType,
          punch.importBatchId,
          punch.punchedAt,
          punch.receivedAt
        ].join(' ').toLowerCase()

        return searchable.includes(query)
      })
      .sort((a, b) =>
        new Date(b.punchedAt || 0) - new Date(a.punchedAt || 0)
      )
  }, [punches, search])

  const viewPaysheet = async paysheet => {
    setSelectedPaysheet(paysheet)
    setPaysheetItems([])
    setDetailsError('')
    setDetailsLoading(true)

    try {
      setPaysheetItems(await getPaysheetItems(paysheet.id))
    } catch (err) {
      setDetailsError(err.message)

      if (err.message.toLowerCase().includes('session is invalid or expired')) {
        handleLogout()
      }
    } finally {
      setDetailsLoading(false)
    }
  }

  const pageDescription = {
    Dashboard: 'Your workforce at a glance.',
    Workers: 'Manage your workforce and worker information.',
    Contractors: 'Manage contractor information and associations.',
    'Admin Accounts': 'Create and manage administrator access.',
    Attendance: 'Monitor daily attendance and payable working time.',
    'Punch Records': 'Review worker punch activity.',
    Paysheets: 'Review wage calculations and payout records.',
    Adjustments: 'Review wage adjustments and corrections.'
  }

  const stats = [
    { label: 'Active workers', value: activeWorkers, icon: '♙', tone: 'purple', note: 'Registered workforce' },
    { label: 'Present today', value: present, icon: '✓', tone: 'green', note: 'Full day and half day' },
    { label: 'Absent today', value: absent, icon: '−', tone: 'red', note: 'Marked absent' },
    { label: 'Incomplete', value: incomplete, icon: '◷', tone: 'orange', note: 'Attendance pending' }
  ]

  if (!token || !currentUser) {
    return (
      <div className="login-screen">
        <div className="login-theme">
          <select
            className="theme-select"
            value={theme}
            onChange={e => setTheme(e.target.value)}
            aria-label="Select appearance"
          >
            <option value="light">☀ Light</option>
            <option value="dark">☾ Dark</option>
            <option value="system">⚙ System</option>
          </select>
        </div>

        <div className="login-container">
          <div className="login-brand">
            <div className="brand-icon">A</div>
            <div>
              <h2>AttendEase</h2>
              <span>WORKFORCE MANAGEMENT</span>
            </div>
          </div>

          <div className="login-heading">
            <h1>Welcome back</h1>
            <p>Sign in to manage your workforce and wage payouts.</p>
          </div>

          <form onSubmit={handleLogin}>
            <div className="login-field">
              <label htmlFor="admin-email">Email address</label>
              <input
                id="admin-email"
                type="email"
                placeholder="Enter your admin email"
                value={email}
                onChange={e => setEmail(e.target.value)}
                autoComplete="username"
                required
              />
            </div>

            <div className="login-field">
              <label htmlFor="admin-password">Password</label>
              <div className="login-password">
                <input
                  id="admin-password"
                  type={showPassword ? 'text' : 'password'}
                  placeholder="Enter your password"
                  value={password}
                  onChange={e => setPassword(e.target.value)}
                  autoComplete="current-password"
                  required
                />

                <button
                  type="button"
                  className="password-toggle"
                  onClick={() => setShowPassword(!showPassword)}
                >
                  {showPassword ? 'Hide' : 'Show'}
                </button>
              </div>
            </div>

            {loginError && (
              <div className="login-error" role="alert">
                {loginError}
              </div>
            )}

            <button
              className="login-button"
              type="submit"
              disabled={loginLoading}
            >
              {loginLoading ? 'Signing in...' : 'Sign in'}
            </button>
          </form>

          <p className="login-footer">
            AttendEase Workforce Management
          </p>
        </div>
      </div>
    )
  }

  return (
    <div className="app-shell">
      {sidebarOpen && (
        <button
          className="sidebar-overlay"
          aria-label="Close navigation"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      <aside className={`sidebar ${sidebarOpen ? 'sidebar-open' : ''}`}>
        <div className="brand">
          <div className="brand-icon">A</div>

          <div className="brand-text">
            <h2>AttendEase</h2>
            <span>Workforce Management</span>
          </div>

          <button
            className="sidebar-close"
            onClick={() => setSidebarOpen(false)}
            aria-label="Close sidebar"
          >
            ×
          </button>
        </div>

        {['OVERVIEW', 'MANAGEMENT', 'FINANCE'].map(group => (
          <div className="nav-group" key={group}>
            <div className="menu-label">{group}</div>

            <nav>
              {navigation.filter(item => item.group === group).map(item => (
                <button
                  key={item.name}
                  className={`nav-item ${activePage === item.name ? 'active' : ''}`}
                  onClick={() => openPage(item.name)}
                >
                  <span className="nav-icon">{item.icon}</span>
                  <span>{item.name}</span>
                  {activePage === item.name && (
                    <span className="nav-active-mark" />
                  )}
                </button>
              ))}
            </nav>
          </div>
        ))}

        <div className="sidebar-bottom">
          <div className="profile">
            <div className="avatar">{initials}</div>

            <div className="profile-info">
              <strong>{userName}</strong>
              <span>Administrator</span>
            </div>

            <button
              className="logout-button"
              onClick={handleLogout}
              title="Sign out"
              aria-label="Sign out"
            >
              ↪
            </button>
          </div>
        </div>
      </aside>

      <main className="main">
        <header className="topbar">
          <div className="topbar-left">
            <button
              className="mobile-menu-button"
              onClick={() => setSidebarOpen(true)}
              aria-label="Open navigation"
            >
              ☰
            </button>

            <div>
              <h1>{activePage}</h1>
              <p>{pageDescription[activePage]}</p>
            </div>
          </div>

          <div className="top-actions">
            <select
              className="theme-select"
              value={theme}
              onChange={e => setTheme(e.target.value)}
              aria-label="Select appearance"
            >
              <option value="light">☀ Light</option>
              <option value="dark">☾ Dark</option>
              <option value="system">⚙ System</option>
            </select>

            <div className="date-display">
              ◷ {new Date().toLocaleDateString('en-IN', {
                day: 'numeric',
                month: 'short',
                year: 'numeric'
              })}
            </div>

            <div className="top-avatar">{initials}</div>
          </div>
        </header>

        <div className="content">
          {error && (
            <div className="app-alert">
              <span>{error}</span>
              <button onClick={() => setError('')}>×</button>
            </div>
          )}

          {activePage === 'Dashboard' && (
            <>
              <section className="welcome">
                <div>
                  <span className="eyebrow">WORKSPACE OVERVIEW</span>
                  <h2>Good to see you, {userName.split(' ')[0]}!</h2>
                  <p>Here's what's happening with your workforce today.</p>
                </div>

                <button
                  className="primary-button"
                  onClick={() => openPage('Attendance')}
                >
                  View attendance <span>→</span>
                </button>
              </section>

              {loading ? (
                <div className="panel loading-panel">
                  Loading your dashboard...
                </div>
              ) : (
                <>
                  <section className="stats-grid">
                    {stats.map(stat => (
                      <div className="stat-card" key={stat.label}>
                        <div className="stat-top">
                          <span>{stat.label}</span>
                          <div className={`stat-icon ${stat.tone}`}>
                            {stat.icon}
                          </div>
                        </div>

                        <h2>{stat.value}</h2>
                        <p>{stat.note}</p>
                      </div>
                    ))}
                  </section>

                  <section className="dashboard-grid">
                    <div className="panel wage-panel">
                      <div className="panel-heading">
                        <div>
                          <h3>Today's wage overview</h3>
                          <p>Calculated attendance wages</p>
                        </div>
                        <span className="period">TODAY</span>
                      </div>

                      <div className="wage-amount">{money(todayWages)}</div>
                      <div className="wage-caption">Total calculated wages</div>

                      <div className="wage-breakdown">
                        <div>
                          <span>Workers present</span>
                          <strong>{present}</strong>
                        </div>
                        <div>
                          <span>Payable time</span>
                          <strong>{minutes(payableMinutes)}</strong>
                        </div>
                      </div>
                    </div>

                    <div className="panel paysheet-panel">
                      <div className="panel-heading">
                        <div>
                          <h3>Paysheet summary</h3>
                          <p>Current payout status</p>
                        </div>

                        <button
                          className="text-button"
                          onClick={() => openPage('Paysheets')}
                        >
                          View all →
                        </button>
                      </div>

                      {[
                        ['Draft', draftCount, 'draft'],
                        ['Approved', approvedCount, 'approved'],
                        ['Paid', paidCount, 'paid']
                      ].map(([label, count, tone]) => (
                        <div className="paysheet-row" key={label}>
                          <span className={`status-dot ${tone}`} />
                          <span>{label}</span>
                          <strong>{count}</strong>
                        </div>
                      ))}
                    </div>
                  </section>

                  <section className="panel attendance-panel">
                    <div className="panel-heading">
                      <div>
                        <h3>Recent attendance</h3>
                        <p>Latest records across all attendance dates, newest first</p>
                      </div>

                      <button
                        className="text-button"
                        onClick={() => openPage('Attendance')}
                      >
                        All records →
                      </button>
                    </div>

                    <div className="table-wrapper">
                      <table>
                        <thead>
                          <tr>
                            <th>WORKER</th>
                            <th>DATE</th>
                            <th>PAYABLE TIME</th>
                            <th>OVERTIME</th>
                            <th>STATUS</th>
                            <th>WAGE</th>
                          </tr>
                        </thead>

                        <tbody>
                          {[...attendance]
                            .sort((a, b) =>
                              new Date(b.attendanceDate) - new Date(a.attendanceDate)
                            )
                            .slice(0, 5)
                            .map(record => (
                              <tr key={record.id}>
                                <td>
                                  <div className="worker-cell">
                                    <div className="worker-avatar">
                                      {record.workerName?.charAt(0) || '?'}
                                    </div>
                                    <div>
                                      <strong>{record.workerName}</strong>
                                      <span>Worker #{record.workerId}</span>
                                    </div>
                                  </div>
                                </td>

                                <td>{formatDate(record.attendanceDate)}</td>
                                <td>{minutes(record.payableMinutes)}</td>
                                <td>{minutes(record.overtimeMinutes)}</td>
                                <td>
                                  <span className={`badge ${statusClass(record.status)}`}>
                                    {formatStatus(record.status)}
                                  </span>
                                </td>
                                <td><strong>{money(record.totalAmount)}</strong></td>
                              </tr>
                            ))}

                          {!attendance.length && (
                            <tr>
                              <td colSpan="6" className="empty-cell">
                                No attendance records found.
                              </td>
                            </tr>
                          )}
                        </tbody>
                      </table>
                    </div>
                  </section>
                </>
              )}
            </>
          )}


{activePage === 'Workers' && (
  <section className="panel page-panel">
    <div className="page-toolbar">
      <div>
        <h2>Workers</h2>
        <p>
          {workers.length} registered workers · {activeWorkers} active
        </p>
      </div>

      <input
        className="search-input"
        value={search}
        onChange={e => setSearch(e.target.value)}
        placeholder="Search workers..."
      />
    </div>

    <div className="contractor-create-section">
      <div className="panel-heading">
        <div>
          <h3>Add New Worker</h3>
          <p>Register a worker under an existing contractor.</p>
        </div>
      </div>

      <form
        onSubmit={handleCreateWorker}
        className="admin-register-form"
      >
        <div className="form-group">
          <label htmlFor="worker-full-name">Worker Name</label>
          <input
            id="worker-full-name"
            type="text"
            value={workerFullName}
            onChange={e => setWorkerFullName(e.target.value)}
            placeholder="Enter worker full name"
            maxLength={150}
            required
          />
        </div>

        <div className="form-group">
          <label htmlFor="worker-code">Worker Code</label>
          <input
            id="worker-code"
            type="text"
            value={workerCode}
            onChange={e => setWorkerCode(e.target.value)}
            placeholder="Example: W002"
            maxLength={50}
            required
          />
        </div>

        <div className="form-group">
          <label htmlFor="worker-contractor">Contractor</label>
          <select
            id="worker-contractor"
            value={workerContractorId}
            onChange={e => setWorkerContractorId(e.target.value)}
            required
          >
            <option value="">Select contractor</option>

            {contractors
              .filter(c => c.active)
              .map(contractor => (
                <option
                  key={contractor.id}
                  value={contractor.id}
                >
                  {contractor.name} (#{contractor.id})
                </option>
              ))}
          </select>
        </div>

        <div className="form-group">
          <label htmlFor="worker-skill">Skill Level</label>
          <select
            id="worker-skill"
            value={workerSkillLevel}
            onChange={e => setWorkerSkillLevel(e.target.value)}
            required
          >
            <option value="UNSKILLED">Unskilled</option>
            <option value="SEMI_SKILLED">Semi Skilled</option>
            <option value="SKILLED">Skilled</option>
          </select>
        </div>

        <div className="form-group">
          <label htmlFor="worker-status">Status</label>
          <select
            id="worker-status"
            value={workerActive ? 'true' : 'false'}
            onChange={e => setWorkerActive(e.target.value === 'true')}
          >
            <option value="true">Active</option>
            <option value="false">Inactive</option>
          </select>
        </div>

        {workerError && (
          <div className="form-error" role="alert">
            {workerError}
          </div>
        )}

        {workerSuccess && (
          <div className="form-success" role="status">
            {workerSuccess}
          </div>
        )}

        <button
          type="submit"
          className="primary-button"
          disabled={
            workerLoading ||
            contractors.filter(c => c.active).length === 0
          }
        >
          {workerLoading ? 'Creating worker...' : '+ Add Worker'}
        </button>

        {contractors.filter(c => c.active).length === 0 && (
          <p className="form-error">
            Create an active contractor before adding a worker.
          </p>
        )}
      </form>
    </div>

    <div className="panel-heading">
      <div>
        <h3>Registered Workers</h3>
        <p>Worker directory and employment status.</p>
      </div>
    </div>

    {loading ? (
      <p className="loading-panel">Loading workers...</p>
    ) : (
      <div className="table-wrapper">
        <table>
          <thead>
            <tr>
              <th>WORKER</th>
              <th>WORKER CODE</th>
              <th>SKILL LEVEL</th>
              <th>CONTRACTOR ID</th>
              <th>STATUS</th>
            </tr>
          </thead>

          <tbody>
            {filteredWorkers.map(worker => (
              <tr key={worker.id}>
                <td>
                  <div className="worker-cell">
                    <div className="worker-avatar">
                      {worker.fullName?.charAt(0) || '?'}
                    </div>
                    <div>
                      <strong>{worker.fullName}</strong>
                      <span>Worker #{worker.id}</span>
                    </div>
                  </div>
                </td>

                <td>{worker.workerCode || '—'}</td>
                <td>{worker.skillLevel || '—'}</td>
                <td>{worker.contractorId || '—'}</td>
                <td>
                  <span className={`badge ${worker.active ? 'paid' : 'absent'}`}>
                    {worker.active ? 'Active' : 'Inactive'}
                  </span>
                </td>
              </tr>
            ))}

            {!filteredWorkers.length && (
              <tr>
                <td colSpan="5" className="empty-cell">
                  No matching workers found.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    )}
  </section>
)}
          {activePage === 'Contractors' && (
            <section className="panel page-panel">
              <div className="page-toolbar">
                <div>
                  <h2>Contractors</h2>
                  <p>
                    {contractors.length} registered contractors ·{' '}
                    {contractors.filter(c => c.active).length} active
                  </p>
                </div>

                <input
                  className="search-input"
                  value={search}
                  onChange={e => setSearch(e.target.value)}
                  placeholder="Search contractors..."
                />
              </div>

              <div className="contractor-create-section">
                <div className="panel-heading">
                  <div>
                    <h3>Add New Contractor</h3>
                    <p>Register a contractor to manage their workforce.</p>
                  </div>
                </div>

                <form
                  onSubmit={handleCreateContractor}
                  className="admin-register-form"
                >
                  <div className="form-group">
                    <label htmlFor="contractor-name">
                      Contractor Name
                    </label>
                    <input
                      id="contractor-name"
                      type="text"
                      value={contractorName}
                      onChange={e => setContractorName(e.target.value)}
                      placeholder="Enter contractor name"
                      maxLength={150}
                      required
                    />
                  </div>

                  <div className="form-group">
                    <label htmlFor="contractor-contact">
                      Contact Number
                    </label>
                    <input
                      id="contractor-contact"
                      type="tel"
                      value={contractorContact}
                      onChange={e => setContractorContact(e.target.value)}
                      placeholder="Enter contact number"
                      maxLength={20}
                    />
                  </div>

                  {contractorError && (
                    <div className="form-error" role="alert">
                      {contractorError}
                    </div>
                  )}

                  {contractorSuccess && (
                    <div className="form-success" role="status">
                      {contractorSuccess}
                    </div>
                  )}

                  <button
                    type="submit"
                    className="primary-button"
                    disabled={contractorLoading}
                  >
                    {contractorLoading
                      ? 'Creating contractor...'
                      : '+ Add Contractor'}
                  </button>
                </form>
              </div>

              <div className="panel-heading">
                <div>
                  <h3>Registered Contractors</h3>
                  <p>Contractor directory and contact information.</p>
                </div>
              </div>

              {loading ? (
                <p className="loading-panel">Loading contractors...</p>
              ) : (
                <div className="table-wrapper">
                  <table>
                    <thead>
                      <tr>
                        <th>CONTRACTOR ID</th>
                        <th>CONTRACTOR NAME</th>
                        <th>CONTACT NUMBER</th>
                        <th>REGISTERED DATE</th>
                        <th>STATUS</th>
                      </tr>
                    </thead>

                    <tbody>
                      {filteredContractors.map(contractor => (
                        <tr key={contractor.id}>
                          <td><strong>#{contractor.id}</strong></td>
                          <td>{contractor.name}</td>
                          <td>{contractor.contactNumber || '—'}</td>
                          <td>
                            {contractor.createdAt
                              ? new Date(contractor.createdAt).toLocaleDateString('en-IN')
                              : '—'}
                          </td>
                          <td>
                            <span className={`badge ${contractor.active ? 'paid' : 'absent'}`}>
                              {contractor.active ? 'Active' : 'Inactive'}
                            </span>
                          </td>
                        </tr>
                      ))}

                      {!filteredContractors.length && (
                        <tr>
                          <td colSpan="5" className="empty-cell">
                            No contractors found.
                          </td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              )}
            </section>
          )}

          {activePage === 'Attendance' && (
            <section className="panel page-panel">
              <div className="page-toolbar">
                <div>
                  <h2>Attendance records</h2>
                  <p>{attendance.length} records available</p>
                </div>

                <input
                  className="search-input"
                  value={search}
                  onChange={e => setSearch(e.target.value)}
                  placeholder="Search worker, date or status..."
                />
              </div>

              {loading ? (
                <p className="loading-panel">Loading attendance...</p>
              ) : (
                <div className="table-wrapper">
                  <table>
                    <thead>
                      <tr>
                        <th>WORKER</th>
                        <th>DATE</th>
                        <th>STATUS</th>
                        <th>LATE</th>
                        <th>PAYABLE TIME</th>
                        <th>OVERTIME</th>
                        <th>WAGE</th>
                        <th>FINALIZED</th>
                      </tr>
                    </thead>

                    <tbody>
                      {filteredAttendance.map(record => (
                        <tr key={record.id}>
                          <td>
                            <div className="worker-cell">
                              <div className="worker-avatar">
                                {record.workerName?.charAt(0) || '?'}
                              </div>
                              <div>
                                <strong>{record.workerName}</strong>
                                <span>Worker #{record.workerId}</span>
                              </div>
                            </div>
                          </td>

                          <td>{formatDate(record.attendanceDate)}</td>
                          <td>
                            <span className={`badge ${statusClass(record.status)}`}>
                              {formatStatus(record.status)}
                            </span>
                          </td>
                          <td>{record.late ? 'Yes' : 'No'}</td>
                          <td>{minutes(record.payableMinutes)}</td>
                          <td>{minutes(record.overtimeMinutes)}</td>
                          <td><strong>{money(record.totalAmount)}</strong></td>
                          <td>{record.finalized ? 'Yes' : 'No'}</td>
                        </tr>
                      ))}

                      {!filteredAttendance.length && (
                        <tr>
                          <td colSpan="8" className="empty-cell">
                            No matching attendance records.
                          </td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              )}
            </section>
          )}

          {activePage === 'Punch Records' && (
            <section className="panel page-panel">
              <div className="page-toolbar">
                <div>
                  <h2>Punch Records</h2>
                  <p>
                    {punches.length} punch records ·{' '}
                    {punches.filter(p => p.punchType === 'IN').length} IN ·{' '}
                    {punches.filter(p => p.punchType === 'OUT').length} OUT
                  </p>
                </div>

                <div className="punch-toolbar-actions">
                  <input
                    className="search-input"
                    value={search}
                    onChange={e => setSearch(e.target.value)}
                    placeholder="Search punch records..."
                  />

                  <button
                    type="button"
                    className="primary-button"
                    onClick={refreshPunches}
                    disabled={punchLoading}
                  >
                    {punchLoading ? 'Refreshing...' : '↻ Refresh'}
                  </button>
                </div>
              </div>

              {punchError && (
                <div className="app-alert" role="alert">
                  <span>{punchError}</span>
                  <button onClick={() => setPunchError('')}>×</button>
                </div>
              )}

              {loading && !punches.length ? (
                <p className="loading-panel">Loading punch records...</p>
              ) : (
                <div className="table-wrapper">
                  <table>
                    <thead>
                      <tr>
                        <th>WORKER</th>
                        <th>PUNCH TYPE</th>
                        <th>PUNCH DATE & TIME</th>
                        <th>EXTERNAL PUNCH ID</th>
                        <th>RECEIVED AT</th>
                        <th>IMPORT BATCH</th>
                      </tr>
                    </thead>

                    <tbody>
                      {filteredPunches.map(punch => {
                        const worker = punch.worker || {}
                        const punchType = String(punch.punchType || '').toUpperCase()

                        return (
                          <tr key={punch.id}>
                            <td>
                              <div className="worker-cell">
                                <div className="worker-avatar">
                                  {worker.fullName?.charAt(0) || '?'}
                                </div>

                                <div>
                                  <strong>{worker.fullName || 'Unknown worker'}</strong>
                                  <span>
                                    {worker.workerCode
                                      ? `Code: ${worker.workerCode}`
                                      : `Worker #${worker.id || '—'}`}
                                  </span>
                                </div>
                              </div>
                            </td>

                            <td>
                              <span className={`badge ${punchType === 'IN' ? 'paid' : punchType === 'OUT' ? 'approved' : 'incomplete'}`}>
                                {punchType || 'Unknown'}
                              </span>
                            </td>

                            <td>
                              <strong>{formatDateTime(punch.punchedAt)}</strong>
                            </td>

                            <td>
                              <span className="punch-id">
                                {punch.externalPunchId || '—'}
                              </span>
                            </td>

                            <td>{formatDateTime(punch.receivedAt)}</td>

                            <td>
                              {punch.importBatchId ?? '—'}
                            </td>
                          </tr>
                        )
                      })}

                      {!filteredPunches.length && (
                        <tr>
                          <td colSpan="6" className="empty-cell">
                            {search
                              ? 'No punch records match your search.'
                              : 'No punch records found.'}
                          </td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              )}
            </section>
          )}

          {activePage === 'Paysheets' && (
            <section className="panel page-panel">
              {selectedPaysheet ? (
                <>
                  <div className="page-toolbar">
                    <div>
                      <button
                        className="back-button"
                        onClick={() => {
                          setSelectedPaysheet(null)
                          setPaysheetItems([])
                        }}
                      >
                        ← Back to paysheets
                      </button>

                      <h2>Paysheet #{selectedPaysheet.id}</h2>
                      <p>
                        {selectedPaysheet.contractorName} ·{' '}
                        {formatDate(selectedPaysheet.attendanceDate)}
                      </p>
                    </div>

                    <span className={`badge ${statusClass(selectedPaysheet.status)}`}>
                      {formatStatus(selectedPaysheet.status)}
                    </span>
                  </div>

                  <div className="detail-total">
                    <span>Paysheet total</span>
                    <strong>{money(selectedPaysheet.totalAmount)}</strong>
                  </div>

                  {detailsLoading ? (
                    <p className="loading-panel">Loading paysheet items...</p>
                  ) : detailsError ? (
                    <p className="error-message">{detailsError}</p>
                  ) : (
                    <div className="table-wrapper">
                      <table>
                        <thead>
                          <tr>
                            <th>WORKER</th>
                            <th>DAILY RATE</th>
                            <th>BASE WAGE</th>
                            <th>OVERTIME</th>
                            <th>ADJUSTMENTS</th>
                            <th>TOTAL</th>
                          </tr>
                        </thead>

                        <tbody>
                          {paysheetItems.map(item => (
                            <tr key={item.id}>
                              <td><strong>{item.workerName}</strong></td>
                              <td>{money(item.dailyRate)}</td>
                              <td>{money(item.baseAmount)}</td>
                              <td>{money(item.overtimeAmount)}</td>
                              <td>{money(item.adjustmentAmount)}</td>
                              <td><strong>{money(item.totalAmount)}</strong></td>
                            </tr>
                          ))}

                          {!paysheetItems.length && (
                            <tr>
                              <td colSpan="6" className="empty-cell">
                                No worker items found.
                              </td>
                            </tr>
                          )}
                        </tbody>
                      </table>
                    </div>
                  )}
                </>
              ) : (
                <>
                  <div className="page-toolbar">
                    <div>
                      <h2>Paysheets</h2>
                      <p>{paysheets.length} payout records</p>
                    </div>

                    <input
                      className="search-input"
                      value={search}
                      onChange={e => setSearch(e.target.value)}
                      placeholder="Search paysheets..."
                    />
                  </div>

                  {loading ? (
                    <p className="loading-panel">Loading paysheets...</p>
                  ) : (
                    <div className="table-wrapper">
                      <table>
                        <thead>
                          <tr>
                            <th>PAY SHEET</th>
                            <th>CONTRACTOR</th>
                            <th>DATE</th>
                            <th>STATUS</th>
                            <th>AMOUNT</th>
                            <th>ACTION</th>
                          </tr>
                        </thead>

                        <tbody>
                          {filteredPaysheets.map(p => (
                            <tr key={p.id}>
                              <td><strong>#{p.id}</strong></td>
                              <td>{p.contractorName || '—'}</td>
                              <td>{formatDate(p.attendanceDate)}</td>
                              <td>
                                <span className={`badge ${statusClass(p.status)}`}>
                                  {formatStatus(p.status)}
                                </span>
                              </td>
                              <td><strong>{money(p.totalAmount)}</strong></td>
                              <td>
                                <button
                                  className="text-button"
                                  onClick={() => viewPaysheet(p)}
                                >
                                  View details →
                                </button>
                              </td>
                            </tr>
                          ))}

                          {!filteredPaysheets.length && (
                            <tr>
                              <td colSpan="6" className="empty-cell">
                                No matching paysheets found.
                              </td>
                            </tr>
                          )}
                        </tbody>
                      </table>
                    </div>
                  )}
                </>
              )}
            </section>
          )}

          {activePage === 'Admin Accounts' && (
            <section className="panel page-panel">
              <div className="page-toolbar">
                <div>
                  <h2>Create administrator account</h2>
                  <p>Register another administrator to access AttendEase.</p>
                </div>
              </div>

              <form onSubmit={handleRegisterAdmin} className="admin-register-form">
                <div className="form-group">
                  <label htmlFor="admin-full-name">Full name</label>
                  <input
                    id="admin-full-name"
                    type="text"
                    value={adminFullName}
                    onChange={event => setAdminFullName(event.target.value)}
                    placeholder="Enter full name"
                    required
                  />
                </div>

                <div className="form-group">
                  <label htmlFor="new-admin-email">Email address</label>
                  <input
                    id="new-admin-email"
                    type="email"
                    value={adminEmail}
                    onChange={event => setAdminEmail(event.target.value)}
                    placeholder="Enter email address"
                    required
                  />
                </div>

                <div className="form-group">
                  <label htmlFor="new-admin-password">Password</label>
                  <input
                    id="new-admin-password"
                    type="password"
                    value={adminPassword}
                    onChange={event => setAdminPassword(event.target.value)}
                    placeholder="Minimum 8 characters"
                    minLength={8}
                    required
                  />
                </div>

                <div className="form-group">
                  <label htmlFor="new-admin-confirm-password">Confirm password</label>
                  <input
                    id="new-admin-confirm-password"
                    type="password"
                    value={adminConfirmPassword}
                    onChange={event => setAdminConfirmPassword(event.target.value)}
                    placeholder="Re-enter password"
                    minLength={8}
                    required
                  />
                </div>

                {adminRegisterError && (
                  <div className="form-error">{adminRegisterError}</div>
                )}

                {adminRegisterSuccess && (
                  <div className="form-success">{adminRegisterSuccess}</div>
                )}

                <button
                  type="submit"
                  className="primary-button"
                  disabled={adminRegisterLoading}
                >
                  {adminRegisterLoading
                    ? 'Creating account...'
                    : 'Create administrator'}
                </button>
              </form>

              <p className="form-note">
                Only a signed-in administrator can create another administrator account.
              </p>
            </section>
          )}

          {activePage === 'Adjustments' && (
            <section className="panel coming-soon-panel">
              <div className="coming-soon-icon">±</div>

              <span className="eyebrow">MODULE</span>
              <h2>Adjustments</h2>

              <p>This module's interface is being prepared.</p>

              <button
                className="primary-button"
                onClick={() => openPage('Dashboard')}
              >
                Return to dashboard →
              </button>
            </section>
          )}

          <footer className="app-footer">
            © 2026 AttendEase · Daily Attendance & Wage Payout Engine
          </footer>
        </div>
      </main>
    </div>
  )
}

export default App
