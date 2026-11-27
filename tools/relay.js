// Relay: runs Codex on each ready task and records the result for the architect.
const fs = require('fs');
const path = require('path');
const { spawn, execSync } = require('child_process');

const ROOT = path.resolve(__dirname, '..');
const TASKS = path.join(ROOT, 'tasks');
const RESULTS = path.join(ROOT, 'results');
const POLL_MS = 10000;
const TIMEOUT_MS = 60 * 60 * 1000;
const MODEL = process.env.CODEX_MODEL || '';
const DRY = process.argv.includes('--dry');

let busy = false;

function log(msg) {
  console.log('[' + new Date().toLocaleTimeString() + '] ' + msg);
}

function findNextTask() {
  const files = fs.readdirSync(TASKS).filter((f) => /^\d{3}-.+\.md$/.test(f)).sort();
  for (const file of files) {
    const id = file.slice(0, 3);
    const ready = fs.existsSync(path.join(TASKS, id + '.ready'));
    const hasResult = fs.existsSync(path.join(RESULTS, id + '-result.md'));
    const hasLog = fs.existsSync(path.join(RESULTS, id + '-runner.log'));
    if (ready && !hasResult && !hasLog) return { id, file };
  }
  return null;
}

function killTree(pid) {
  try {
    execSync('taskkill /pid ' + pid + ' /t /f', { stdio: 'ignore' });
  } catch (e) {
    log('Could not kill process ' + pid);
  }
}

function runTask(task) {
  return new Promise((resolve) => {
    const prompt =
      'Read AGENTS.md, DECISIONS.md and tasks/' + task.file + '. ' +
      'Do the task exactly as written, then write results/' + task.id + '-result.md ' +
      'using the format in tasks/TEMPLATE.md.';
    const args = ['exec', '-s', 'workspace-write', '--skip-git-repo-check'];
    if (MODEL) args.push('-m', MODEL);
    args.push('-o', 'results\\' + task.id + '-codex-last-message.md', '-');
    const logPath = path.join(RESULTS, task.id + '-runner.log');
    const started = new Date();
    let output = '';
    log('Starting task ' + task.id + ' (' + task.file + ')');
    if (DRY) {
      log('DRY RUN: codex.cmd ' + args.join(' '));
      log('Prompt: ' + prompt);
      return resolve();
    }
    const child = spawn('codex.cmd ' + args.join(' '), { cwd: ROOT, shell: true });
    const timer = setTimeout(() => {
      output += '\n[relay] Timeout reached, stopping Codex.\n';
      killTree(child.pid);
    }, TIMEOUT_MS);
    child.stdout.on('data', (d) => { output += d.toString(); });
    child.stderr.on('data', (d) => { output += d.toString(); });
    child.on('error', (e) => { output += '\n[relay] Failed to start: ' + e.message + '\n'; });
    child.on('close', (code) => {
      clearTimeout(timer);
      const resultExists = fs.existsSync(path.join(RESULTS, task.id + '-result.md'));
      const header =
        'Task: ' + task.id + '\nStarted: ' + started.toISOString() +
        '\nFinished: ' + new Date().toISOString() +
        '\nExit code: ' + code + '\nResult file written: ' + resultExists + '\n\n';
      fs.writeFileSync(logPath, header + output.slice(-60000));
      const latest =
        'Latest finished task: ' + task.id + '\nFinished: ' + new Date().toISOString() +
        '\nExit code: ' + code + '\nResult file written: ' + resultExists + '\n';
      fs.writeFileSync(path.join(RESULTS, 'LATEST.md'), latest);
      log('Finished task ' + task.id + ' (exit ' + code + ', result file: ' + resultExists + ')');
      resolve();
    });
    child.stdin.write(prompt);
    child.stdin.end();
  });
}

async function tick() {
  if (busy) return;
  busy = true;
  try {
    const task = findNextTask();
    if (task) await runTask(task);
  } catch (e) {
    log('Relay error: ' + e.message);
  }
  busy = false;
}

log('Relay started. Watching ' + TASKS + (DRY ? ' (dry run)' : ''));
log('A task runs when tasks/NNN.ready exists and results/NNN-result.md does not.');
tick();
setInterval(tick, POLL_MS);
