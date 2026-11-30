import { presentation } from './presentation.js';

const element = id => document.getElementById(id);
const scenarioList = element('scenarios');
const notice = element('notice');
const runButton = element('run');
const results = new Map();
const labels = ['Vấn đề', 'Giải pháp đã triển khai', 'Kiến trúc và luồng (minh họa)', 'Các bước thực hiện', 'Kết quả kỳ vọng'];
let selected;
let running = false;
let busy = false;

function textElement(tag, text) {
  const node = document.createElement(tag);
  node.textContent = text;
  return node;
}

async function request(path, options) {
  const response = await fetch(path, options);
  const data = await response.json();
  if (!response.ok) throw new Error(data.error ?? 'Không thể kết nối với runner.');
  return data;
}

function showResult() {
  const result = results.get(selected);
  element('placeholder').hidden = Boolean(result);
  element('result').hidden = !result;
  if (!result) return;
  const status = element('result-status');
  status.textContent = result.status + ' · ' + presentation[selected][0];
  status.dataset.state = result.status;
  element('actual').textContent = result.actual;
  element('started').textContent = new Date(result.startedAt).toLocaleString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh' }) + ' ICT';
  element('conclusion').textContent = result.status === 'PASS' ? presentation[selected][6]
    : 'Lần chạy chưa xác nhận kết quả kỳ vọng. Xem phản hồi và bằng chứng trước khi thử lại.';
  element('evidence').textContent = result.evidence.length
    ? JSON.stringify(result.evidence, null, 2) : 'Lần chạy này chưa trả về bằng chứng.';
}

function select(id) {
  selected = id;
  const [title, ...content] = presentation[id];
  element('presentation-title').textContent = title;
  element('notes').replaceChildren(...labels.flatMap((label, index) => [
    textElement('dt', label), textElement('dd', content[index]),
  ]));
  element('sources').replaceChildren(...presentation[id][7].map(path => {
    const entry = document.createElement('li');
    entry.append(textElement('code', path));
    return entry;
  }));
  for (const button of scenarioList.querySelectorAll('button')) {
    button.setAttribute('aria-pressed', String(button.dataset.action === id));
  }
  element('presentation').hidden = false;
  showResult();
}

async function refresh() {
  try {
    const state = await request('/status');
    busy = state.active;
    element('services').replaceChildren(...state.services.map(({ service, state }) => {
      const li = textElement('li', service + ' · ' + state);
      li.dataset.state = state;
      return li;
    }));
    if (!scenarioList.childElementCount) {
      for (const { id } of state.scenarios.filter(scenario => Object.hasOwn(presentation, scenario.id))) {
        const button = textElement('button', presentation[id][0]);
        button.type = 'button';
        button.dataset.action = id;
        button.addEventListener('click', () => select(id));
        scenarioList.append(button);
      }
      if (scenarioList.firstElementChild) select(scenarioList.firstElementChild.dataset.action);
    }
    if (!running) notice.textContent = busy ? 'Một cửa sổ khác đang chạy kịch bản.' : '';
  } catch (error) {
    notice.textContent = 'Không đọc được trạng thái: ' + error.message;
  } finally {
    runButton.disabled = running || busy;
  }
}

async function run() {
  if (running || busy || !selected) return;
  const id = selected;
  running = true;
  runButton.disabled = true;
  notice.textContent = 'Đang chạy: ' + presentation[id][0] + '…';
  const startedAt = new Date().toISOString();
  try {
    results.set(id, await request('/run/' + id, {
      method: 'POST', headers: { 'X-CMS-Demo': 'run' },
    }));
  } catch (error) {
    results.set(id, { status: 'FAIL', actual: error.message, evidence: [], startedAt });
  } finally {
    running = false;
    if (selected === id) showResult();
    await refresh();
  }
}

runButton.addEventListener('click', run);
element('refresh').addEventListener('click', refresh);
await refresh();
