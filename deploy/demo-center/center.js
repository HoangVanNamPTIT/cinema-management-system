const element = id => document.getElementById(id);
const scenarios = element('scenarios');
const notice = element('notice');
let running = false;

async function request(path, options) {
  const response = await fetch(path, options);
  const data = await response.json();
  if (!response.ok) throw new Error(data.error ?? 'Demo center request failed.');
  return data;
}

async function refresh() {
  try {
    const state = await request('/status');
    element('services').replaceChildren(...state.services.map(({ service, state }) => {
      const li = document.createElement('li');
      li.dataset.state = state;
      li.textContent = service + ' · ' + state;
      return li;
    }));
    if (scenarios.childElementCount === 0) {
      for (const scenario of state.scenarios) {
        const button = document.createElement('button');
        button.textContent = scenario.title;
        button.type = 'button';
        button.dataset.action = scenario.id;
        button.addEventListener('click', () => run(scenario));
        scenarios.append(button);
      }
    }
    for (const button of scenarios.querySelectorAll('button')) button.disabled = running || state.active;
    if (!running) notice.textContent = state.active ? 'Another window is running a scenario.' : '';
  } catch (error) {
    notice.textContent = error.message;
  }
}

async function run(scenario) {
  if (running) return;
  running = true;
  for (const button of scenarios.querySelectorAll('button')) button.disabled = true;
  notice.textContent = 'Running ' + scenario.title + '…';
  try {
    const result = await request('/run/' + scenario.id, {
      method: 'POST', headers: { 'X-CMS-Demo': 'run' },
    });
    element('placeholder').hidden = true;
    element('result').hidden = false;
    const status = element('result-status');
    status.textContent = result.status + ' · ' + result.title;
    status.dataset.state = result.status;
    element('expected').textContent = result.expected;
    element('actual').textContent = result.actual;
    element('started').textContent = new Date(result.startedAt).toLocaleString();
    element('evidence').textContent = result.evidence.length ? JSON.stringify(result.evidence, null, 2) : 'No evidence returned.';
  } catch (error) {
    element('placeholder').hidden = true;
    element('result').hidden = false;
    const status = element('result-status');
    status.textContent = 'FAIL · ' + scenario.title;
    status.dataset.state = 'FAIL';
    element('expected').textContent = scenario.expected;
    element('actual').textContent = error.message;
    element('started').textContent = '';
    element('evidence').textContent = 'No evidence returned.';
  } finally {
    running = false;
    await refresh();
  }
}
element('refresh').addEventListener('click', refresh);
await refresh();
