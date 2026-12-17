(() => {
  'use strict';

  const MAX_LENGTH = 200;
  const OPERATORS = '+-*/%';
  const KEY_ALIASES = { x: '*', X: '*' };

  const els = {
    expression: document.getElementById('expression'),
    result: document.getElementById('result'),
    error: document.getElementById('error'),
    history: document.getElementById('history'),
    historyEmpty: document.getElementById('history-empty'),
    clearHistory: document.getElementById('clear-history'),
  };

  // expr: 입력 중인 식(서버로 보내는 형식: * / 사용). fresh: 방금 계산이 끝나 결과가 expr 에 들어 있는 상태.
  const state = { expr: '', fresh: false, lastExpression: '' };

  const toDisplay = (s) => s.replace(/\*/g, '×').replace(/\//g, '÷').replace(/-/g, '−');

  function render() {
    // 윗줄은 계산 직후에만 "이전 식 =" 을 보여주고, 입력 중에는 비워 중복 표시를 피한다.
    els.expression.textContent = state.fresh ? `${toDisplay(state.lastExpression)} =` : '';
    els.result.textContent = state.expr === '' ? '0' : toDisplay(state.expr);
  }

  function showError(message) {
    els.error.textContent = message || '';
  }

  function input(ch) {
    showError('');
    if (state.fresh) {
      // 결과 뒤에 연산자를 누르면 이어서 계산, 숫자/괄호를 누르면 새로 시작
      if (!OPERATORS.includes(ch)) {
        state.expr = '';
      }
      state.fresh = false;
    }
    if (state.expr.length >= MAX_LENGTH) {
      showError('식은 200자를 넘을 수 없습니다.');
      return;
    }
    state.expr += ch;
    render();
  }

  function backspace() {
    showError('');
    if (state.fresh) {
      state.fresh = false;
    }
    state.expr = state.expr.slice(0, -1);
    render();
  }

  function clearAll() {
    state.expr = '';
    state.fresh = false;
    state.lastExpression = '';
    showError('');
    render();
  }

  async function equals() {
    if (state.expr.trim() === '') {
      return;
    }
    const expression = state.expr;
    try {
      const res = await fetch('/api/calculate', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ expression }),
      });
      const body = await res.json();
      if (!res.ok) {
        showError(body.message || '계산할 수 없습니다.');
        return;
      }
      // 응답을 기다리는 사이 사용자가 식을 고쳤다면 오래된 결과는 버린다.
      if (state.expr !== expression) {
        return;
      }
      showError('');
      state.lastExpression = expression;
      state.expr = body.result;
      state.fresh = true;
      render();
      await loadHistory();
    } catch (e) {
      showError('서버와 통신할 수 없습니다.');
    }
  }

  async function loadHistory() {
    try {
      const res = await fetch('/api/history');
      const entries = await res.json();
      renderHistory(entries);
    } catch (e) {
      showError('기록을 불러오지 못했습니다.');
    }
  }

  function renderHistory(entries) {
    els.history.replaceChildren();
    els.historyEmpty.hidden = entries.length > 0;
    for (const entry of entries) {
      const li = document.createElement('li');
      const btn = document.createElement('button');
      btn.type = 'button';
      const expr = document.createElement('span');
      expr.className = 'h-expr';
      expr.textContent = toDisplay(entry.expression);
      const result = document.createElement('span');
      result.className = 'h-result';
      result.textContent = `= ${toDisplay(entry.result)}`;
      btn.append(expr, result);
      btn.addEventListener('click', () => {
        state.expr = entry.expression;
        state.fresh = false;
        showError('');
        render();
      });
      li.append(btn);
      els.history.append(li);
    }
  }

  async function clearHistory() {
    await fetch('/api/history', { method: 'DELETE' });
    await loadHistory();
  }

  // 화면 버튼
  document.querySelector('.keys').addEventListener('click', (event) => {
    const button = event.target.closest('button');
    if (!button) return;
    if (button.dataset.input !== undefined) input(button.dataset.input);
    else if (button.dataset.action === 'equals') equals();
    else if (button.dataset.action === 'backspace') backspace();
    else if (button.dataset.action === 'clear') clearAll();
  });

  els.clearHistory.addEventListener('click', clearHistory);

  // 키보드
  document.addEventListener('keydown', (event) => {
    if (event.ctrlKey || event.metaKey || event.altKey) return;
    // 버튼에 포커스가 있을 때 Enter/Space 의 기본 클릭 동작과 겹치지 않게 한다.
    if (event.key === 'Enter') {
      event.preventDefault();
      equals();
    } else if (event.key === '=') {
      event.preventDefault();
      equals();
    } else if (event.key === 'Backspace') {
      event.preventDefault();
      backspace();
    } else if (event.key === 'Escape') {
      clearAll();
    } else {
      const ch = KEY_ALIASES[event.key] || event.key;
      if (ch.length === 1 && '0123456789.+-*/%()'.includes(ch)) {
        event.preventDefault();
        input(ch);
      }
    }
  });

  render();
  loadHistory();
})();
