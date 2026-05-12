const express = require('express');
const path = require('path');
const { v4: uuidv4 } = require('uuid');
const { getDb, queryAll, queryOne, execute, lastInsertRowId } = require('./database');

const app = express();
const PORT = process.env.PORT || 3000;

app.use(express.json());
app.use(express.static(path.join(__dirname, 'public')));

const VALID_CATEGORIES = ['Ăn uống', 'Di chuyển', 'Mua sắm', 'Hóa đơn', 'Khác'];
const FREE_LIMIT = 50;

// --- Helper: get or create user ---
function getOrCreateUser(userId) {
  let user = queryOne('SELECT * FROM users WHERE id = ?', [userId]);
  if (!user) {
    userId = userId || uuidv4();
    execute('INSERT INTO users (id) VALUES (?)', [userId]);
    user = queryOne('SELECT * FROM users WHERE id = ?', [userId]);
  }
  // Check if PRO has expired
  if (user.isPro && user.proExpireAt && new Date(user.proExpireAt) < new Date()) {
    execute('UPDATE users SET isPro = 0, proExpireAt = NULL WHERE id = ?', [user.id]);
    user.isPro = 0;
    user.proExpireAt = null;
  }
  return user;
}

// --- Middleware: extract userId from header ---
function authMiddleware(req, res, next) {
  const userId = req.headers['x-user-id'];
  if (!userId) {
    return res.status(400).json({ error: 'Missing x-user-id header' });
  }
  req.user = getOrCreateUser(userId);
  next();
}

// --- API: Get user info ---
app.get('/api/me', authMiddleware, (req, res) => {
  res.json({
    id: req.user.id,
    isPro: !!req.user.isPro,
    proExpireAt: req.user.proExpireAt,
    createdAt: req.user.createdAt
  });
});

// --- API: Create new user (returns userId) ---
app.post('/api/register', (req, res) => {
  const userId = uuidv4();
  execute('INSERT INTO users (id) VALUES (?)', [userId]);
  res.json({ id: userId });
});

// --- API: Add expense ---
app.post('/api/expense', authMiddleware, (req, res) => {
  const { amount, category, note, date } = req.body;

  // Validate
  if (!amount || typeof amount !== 'number' || amount <= 0) {
    return res.status(400).json({ error: 'Số tiền không hợp lệ' });
  }
  if (!category || !VALID_CATEGORIES.includes(category)) {
    return res.status(400).json({ error: 'Danh mục không hợp lệ' });
  }

  const expenseDate = date || new Date().toISOString().split('T')[0];

  // Check FREE limit
  if (!req.user.isPro) {
    const row = queryOne('SELECT COUNT(*) as count FROM expenses WHERE userId = ?', [req.user.id]);
    if (row.count >= FREE_LIMIT) {
      return res.status(403).json({
        error: 'Bạn đã đạt giới hạn miễn phí (50 giao dịch). Vui lòng nâng cấp PRO.'
      });
    }
  }

  execute(
    'INSERT INTO expenses (userId, amount, category, note, date) VALUES (?, ?, ?, ?, ?)',
    [req.user.id, amount, category, note || '', expenseDate]
  );

  const id = lastInsertRowId();

  res.json({
    id,
    amount,
    category,
    note: note || '',
    date: expenseDate
  });
});

// --- API: Get expenses by month ---
app.get('/api/expenses', authMiddleware, (req, res) => {
  const month = req.query.month;
  if (!month || !/^\d{4}-\d{2}$/.test(month)) {
    return res.status(400).json({ error: 'Tham số month không hợp lệ (YYYY-MM)' });
  }

  const expenses = queryAll(
    `SELECT id, amount, category, note, date, createdAt
     FROM expenses
     WHERE userId = ? AND strftime('%Y-%m', date) = ?
     ORDER BY date DESC, id DESC`,
    [req.user.id, month]
  );

  res.json(expenses);
});

// --- API: Delete expense ---
app.delete('/api/expense/:id', authMiddleware, (req, res) => {
  const expenseId = parseInt(req.params.id);
  if (isNaN(expenseId)) {
    return res.status(400).json({ error: 'ID không hợp lệ' });
  }

  const expense = queryOne('SELECT * FROM expenses WHERE id = ? AND userId = ?', [expenseId, req.user.id]);
  if (!expense) {
    return res.status(404).json({ error: 'Không tìm thấy giao dịch' });
  }

  execute('DELETE FROM expenses WHERE id = ? AND userId = ?', [expenseId, req.user.id]);
  res.json({ success: true });
});

// --- API: Summary ---
app.get('/api/summary', authMiddleware, (req, res) => {
  const month = req.query.month;
  if (!month || !/^\d{4}-\d{2}$/.test(month)) {
    return res.status(400).json({ error: 'Tham số month không hợp lệ (YYYY-MM)' });
  }

  const totalRow = queryOne(
    `SELECT COALESCE(SUM(amount), 0) as totalAmount
     FROM expenses
     WHERE userId = ? AND strftime('%Y-%m', date) = ?`,
    [req.user.id, month]
  );

  const categoryRows = queryAll(
    `SELECT category, COALESCE(SUM(amount), 0) as total
     FROM expenses
     WHERE userId = ? AND strftime('%Y-%m', date) = ?
     GROUP BY category`,
    [req.user.id, month]
  );

  const byCategory = {};
  categoryRows.forEach(row => {
    byCategory[row.category] = row.total;
  });

  res.json({
    totalAmount: totalRow.totalAmount,
    byCategory
  });
});

// --- API: Monthly stats (PRO only) ---
app.get('/api/stats/monthly', authMiddleware, (req, res) => {
  if (!req.user.isPro) {
    return res.status(403).json({ error: 'Tính năng này chỉ dành cho tài khoản PRO' });
  }

  const rows = queryAll(
    `SELECT strftime('%Y-%m', date) as month, COALESCE(SUM(amount), 0) as total
     FROM expenses
     WHERE userId = ?
     GROUP BY strftime('%Y-%m', date)
     ORDER BY month DESC
     LIMIT 12`,
    [req.user.id]
  );

  res.json(rows);
});

// --- API: Export CSV (PRO only) ---
app.get('/api/export', authMiddleware, (req, res) => {
  if (!req.user.isPro) {
    return res.status(403).json({ error: 'Tính năng này chỉ dành cho tài khoản PRO' });
  }

  const expenses = queryAll(
    `SELECT date, amount, category, note, createdAt
     FROM expenses
     WHERE userId = ?
     ORDER BY date DESC`,
    [req.user.id]
  );

  let csv = 'Ngày,Số tiền,Danh mục,Ghi chú,Ngày tạo\n';
  expenses.forEach(e => {
    const note = (e.note || '').replace(/"/g, '""');
    csv += `${e.date},${e.amount},"${e.category}","${note}",${e.createdAt}\n`;
  });

  res.setHeader('Content-Type', 'text/csv; charset=utf-8');
  res.setHeader('Content-Disposition', 'attachment; filename=expenses.csv');
  res.send('\uFEFF' + csv);
});

// --- API: Upgrade to PRO (Google Play Billing verification placeholder) ---
app.post('/api/upgrade-pro', authMiddleware, (req, res) => {
  const { purchaseToken } = req.body;

  // In production: verify purchaseToken with Google Play Developer API
  // https://developers.google.com/android-publisher/api-ref/rest/v3/purchases.subscriptions
  if (!purchaseToken) {
    return res.status(400).json({ error: 'Missing purchaseToken' });
  }

  const expireAt = new Date();
  expireAt.setDate(expireAt.getDate() + 30);

  execute('UPDATE users SET isPro = 1, proExpireAt = ? WHERE id = ?',
    [expireAt.toISOString(), req.user.id]);

  res.json({
    success: true,
    isPro: true,
    proExpireAt: expireAt.toISOString()
  });
});

// --- Serve frontend ---
app.get('*', (req, res) => {
  res.sendFile(path.join(__dirname, 'public', 'index.html'));
});

// --- Start server after DB init ---
getDb().then(() => {
  app.listen(PORT, () => {
    console.log(`Expense Tracker running at http://localhost:${PORT}`);
  });
}).catch(err => {
  console.error('Failed to initialize database:', err);
  process.exit(1);
});
