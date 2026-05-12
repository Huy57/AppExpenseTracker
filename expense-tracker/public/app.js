// --- State ---
let userId = localStorage.getItem('expense_tracker_userId');
let currentMonth = new Date().toISOString().slice(0, 7); // YYYY-MM
let isPro = false;
let chart = null;

// --- API helpers ---
async function api(method, path, body) {
  const opts = {
    method,
    headers: { 'Content-Type': 'application/json' }
  };
  if (userId) opts.headers['x-user-id'] = userId;
  if (body) opts.body = JSON.stringify(body);

  const res = await fetch(path, opts);
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || 'Loi khong xac dinh');
  return data;
}

// --- Init ---
async function init() {
  if (!userId) {
    const data = await api('POST', '/api/register');
    userId = data.id;
    localStorage.setItem('expense_tracker_userId', userId);
  }
  await loadUserStatus();
  setMonthLabel();
  await Promise.all([loadSummary(), loadExpenses()]);
  if (isPro) loadChart('category');
  setupEventListeners();
}

// --- Load user status ---
async function loadUserStatus() {
  const user = await api('GET', '/api/me');
  isPro = user.isPro;
  renderUserStatus(user);
  renderUpgradeSection(user);

  document.getElementById('chart-section').style.display = isPro ? 'block' : 'none';
  document.getElementById('export-btn').style.display = isPro ? 'inline-block' : 'none';
}

function renderUserStatus(user) {
  const el = document.getElementById('user-status');
  if (user.isPro) {
    el.className = 'user-status pro';
    el.textContent = 'PRO';
  } else {
    el.className = 'user-status free';
    el.textContent = 'FREE';
  }
}

function renderUpgradeSection(user) {
  const el = document.getElementById('upgrade-section');
  if (user.isPro) {
    const expDate = user.proExpireAt ? new Date(user.proExpireAt).toLocaleDateString('vi-VN') : 'N/A';
    el.innerHTML = `
      <p class="pro-status">Tai khoan PRO</p>
      <p>Het han: ${expDate}</p>
    `;
    el.style.borderColor = '#28a745';
  } else {
    el.innerHTML = `
      <h3>Nang cap PRO - 49.000d / thang</h3>
      <p>Khong gioi han giao dich, bieu do thong ke, xuat CSV</p>
      <button class="btn btn-upgrade" onclick="upgradePro()">Nang cap ngay</button>
    `;
  }
}

// --- Month navigation ---
function setMonthLabel() {
  const [y, m] = currentMonth.split('-');
  document.getElementById('current-month-label').textContent = `Thang ${parseInt(m)}/${y}`;
}

function changeMonth(delta) {
  const [y, m] = currentMonth.split('-').map(Number);
  const d = new Date(y, m - 1 + delta, 1);
  currentMonth = d.toISOString().slice(0, 7);
  setMonthLabel();
  loadSummary();
  loadExpenses();
  if (isPro) loadChart('category');
}

// --- Load summary ---
async function loadSummary() {
  const data = await api('GET', `/api/summary?month=${currentMonth}`);
  document.getElementById('total-amount').textContent = formatVND(data.totalAmount);

  const container = document.getElementById('category-summary');
  container.innerHTML = '';
  Object.entries(data.byCategory).forEach(([cat, total]) => {
    const tag = document.createElement('span');
    tag.className = 'category-tag';
    tag.textContent = `${cat}: ${formatVND(total)}`;
    container.appendChild(tag);
  });
}

// --- Load expenses ---
async function loadExpenses() {
  const expenses = await api('GET', `/api/expenses?month=${currentMonth}`);
  const tbody = document.getElementById('expense-tbody');
  const noExpenses = document.getElementById('no-expenses');
  const countEl = document.getElementById('expense-count');

  tbody.innerHTML = '';

  if (expenses.length === 0) {
    noExpenses.style.display = 'block';
    countEl.textContent = '';
  } else {
    noExpenses.style.display = 'none';
    expenses.forEach(e => {
      const tr = document.createElement('tr');
      tr.innerHTML = `
        <td>${formatDate(e.date)}</td>
        <td>${formatVND(e.amount)}</td>
        <td>${escapeHtml(e.category)}</td>
        <td>${escapeHtml(e.note)}</td>
        <td><button class="btn btn-danger" onclick="deleteExpense(${e.id})">Xoa</button></td>
      `;
      tbody.appendChild(tr);
    });
    if (!isPro) {
      countEl.textContent = `${expenses.length} giao dich thang nay (gioi han FREE: 50)`;
    } else {
      countEl.textContent = `${expenses.length} giao dich thang nay`;
    }
  }
}

// --- Add expense ---
async function addExpense(e) {
  e.preventDefault();
  const errorEl = document.getElementById('form-error');
  errorEl.textContent = '';

  const amount = parseFloat(document.getElementById('amount').value);
  const category = document.getElementById('category').value;
  const note = document.getElementById('note').value.trim();
  const date = document.getElementById('date').value || undefined;

  try {
    await api('POST', '/api/expense', { amount, category, note, date });
    document.getElementById('expense-form').reset();
    document.getElementById('date').value = new Date().toISOString().split('T')[0];
    await Promise.all([loadSummary(), loadExpenses()]);
    if (isPro) loadChart('category');
  } catch (err) {
    errorEl.textContent = err.message;
  }
}

// --- Delete expense ---
async function deleteExpense(id) {
  if (!confirm('Xoa giao dich nay?')) return;
  try {
    await api('DELETE', `/api/expense/${id}`);
    await Promise.all([loadSummary(), loadExpenses()]);
    if (isPro) loadChart('category');
  } catch (err) {
    alert(err.message);
  }
}

// --- Upgrade to PRO ---
async function upgradePro() {
  // In production: trigger Google Play Billing flow and get purchaseToken
  // For demo: simulate with a dummy token
  const confirm_ = confirm('Nang cap tai khoan PRO voi gia 49.000d/thang?\n(Demo: se kich hoat ngay)');
  if (!confirm_) return;

  try {
    await api('POST', '/api/upgrade-pro', { purchaseToken: 'demo-token-' + Date.now() });
    await loadUserStatus();
    await Promise.all([loadSummary(), loadExpenses()]);
    if (isPro) loadChart('category');
    alert('Nang cap PRO thanh cong!');
  } catch (err) {
    alert(err.message);
  }
}

// --- Export CSV ---
async function exportCSV() {
  const link = document.createElement('a');
  link.href = `/api/export`;
  // Add userId header via fetch
  const res = await fetch('/api/export', {
    headers: { 'x-user-id': userId }
  });
  if (!res.ok) {
    const data = await res.json();
    alert(data.error);
    return;
  }
  const blob = await res.blob();
  const url = URL.createObjectURL(blob);
  link.href = url;
  link.download = 'expenses.csv';
  link.click();
  URL.revokeObjectURL(url);
}

// --- Charts (PRO) ---
async function loadChart(type) {
  if (!isPro) return;

  const canvas = document.getElementById('expense-chart');
  if (chart) chart.destroy();

  if (type === 'category') {
    const data = await api('GET', `/api/summary?month=${currentMonth}`);
    const labels = Object.keys(data.byCategory);
    const values = Object.values(data.byCategory);

    if (labels.length === 0) {
      chart = null;
      return;
    }

    chart = new Chart(canvas, {
      type: 'doughnut',
      data: {
        labels,
        datasets: [{
          data: values,
          backgroundColor: ['#4285f4', '#ea4335', '#fbbc04', '#34a853', '#9334e6']
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: true,
        plugins: {
          legend: { position: 'bottom' }
        }
      }
    });
  } else if (type === 'monthly') {
    try {
      const data = await api('GET', '/api/stats/monthly');
      const labels = data.map(d => d.month);
      const values = data.map(d => d.total);

      chart = new Chart(canvas, {
        type: 'bar',
        data: {
          labels,
          datasets: [{
            label: 'Tong chi (VND)',
            data: values,
            backgroundColor: '#4285f4'
          }]
        },
        options: {
          responsive: true,
          maintainAspectRatio: true,
          scales: { y: { beginAtZero: true } },
          plugins: { legend: { display: false } }
        }
      });
    } catch (err) {
      alert(err.message);
    }
  }
}

// --- Event listeners ---
function setupEventListeners() {
  document.getElementById('expense-form').addEventListener('submit', addExpense);
  document.getElementById('prev-month').addEventListener('click', () => changeMonth(-1));
  document.getElementById('next-month').addEventListener('click', () => changeMonth(1));
  document.getElementById('export-btn').addEventListener('click', exportCSV);
  document.getElementById('date').value = new Date().toISOString().split('T')[0];

  // Chart tabs
  document.querySelectorAll('.chart-tabs .btn').forEach(btn => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('.chart-tabs .btn').forEach(b => b.classList.remove('active'));
      btn.classList.add('active');
      loadChart(btn.dataset.chart);
    });
  });
}

// --- Helpers ---
function formatVND(amount) {
  return new Intl.NumberFormat('vi-VN').format(amount) + ' VND';
}

function formatDate(dateStr) {
  const [y, m, d] = dateStr.split('-');
  return `${d}/${m}`;
}

function escapeHtml(str) {
  const div = document.createElement('div');
  div.textContent = str;
  return div.innerHTML;
}

// --- Start ---
init().catch(err => console.error('Init error:', err));
