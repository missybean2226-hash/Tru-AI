import { Pool } from "pg";
import { Sandbox } from "railway";

const required = ["DATABASE_URL", "RAILWAY_TOKEN"];
for (const key of required) {
  if (!process.env[key]) throw new Error(`${key} is required`);
}

const pollMs = Number.parseInt(process.env.APRIL_WORKER_POLL_MS ?? "2000", 10);
const pool = new Pool({
  connectionString: process.env.DATABASE_URL,
  max: 3,
  connectionTimeoutMillis: 10000,
  idleTimeoutMillis: 30000,
});

let stopping = false;
process.on("SIGTERM", () => { stopping = true; });
process.on("SIGINT", () => { stopping = true; });

const clip = (value, max = 20000) => String(value ?? "").slice(-max);

async function claimJob() {
  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const result = await client.query(`
      SELECT id, source_snapshot, timeout_seconds
      FROM april_execution_jobs
      WHERE status = 'queued'
      ORDER BY created_at
      FOR UPDATE SKIP LOCKED
      LIMIT 1
    `);
    if (result.rowCount === 0) {
      await client.query("COMMIT");
      return null;
    }
    const job = result.rows[0];
    await client.query(
      "UPDATE april_execution_jobs SET status = 'running', started_at = now() WHERE id = $1",
      [job.id],
    );
    await client.query("COMMIT");
    return job;
  } catch (error) {
    await client.query("ROLLBACK");
    throw error;
  } finally {
    client.release();
  }
}

async function finishJob(id, status, stdout, stderr, exitCode) {
  await pool.query(`
    UPDATE april_execution_jobs
    SET status = $2, stdout = $3, stderr = $4, exit_code = $5, finished_at = now()
    WHERE id = $1 AND status = 'running'
  `, [id, status, clip(stdout), clip(stderr), exitCode]);
}

async function execute(job) {
  let sandbox;
  try {
    sandbox = await Sandbox.create({
      image: "python:3.12-alpine",
      networkIsolation: "ISOLATED",
      resources: { cpu: 0.5, memoryGB: 0.5 },
      idleTimeoutMinutes: 1,
    });
    await sandbox.files.write("/tmp/april_main.py", job.source_snapshot);
    const result = await sandbox.exec(
      "python -I /tmp/april_main.py",
      { timeoutSec: Math.min(20, Math.max(1, Number(job.timeout_seconds))) },
    );
    if (result.timedOut) {
      return ["timed_out", clip(result.stdout), clip(result.stderr || "Execution time limit reached"), null];
    }
    const code = Number(result.exitCode ?? 1);
    return [code === 0 ? "succeeded" : "failed", clip(result.stdout), clip(result.stderr), code];
  } catch (error) {
    return ["failed", "", `Isolated runner error: ${error?.name ?? "Error"}`, null];
  } finally {
    if (sandbox) {
      try { await sandbox.destroy(); }
      catch (error) { console.error("Sandbox cleanup failed", error?.name ?? "Error"); }
    }
  }
}

async function main() {
  console.log("April isolated execution worker starting");
  while (!stopping) {
    try {
      const job = await claimJob();
      if (!job) {
        await new Promise(resolve => setTimeout(resolve, pollMs));
        continue;
      }
      const outcome = await execute(job);
      await finishJob(job.id, ...outcome);
    } catch (error) {
      console.error("Worker loop error", error?.name ?? "Error");
      await new Promise(resolve => setTimeout(resolve, pollMs));
    }
  }
  await pool.end();
  console.log("April execution worker stopped");
}

main().catch(error => {
  console.error("Fatal worker error", error?.name ?? "Error");
  process.exitCode = 1;
});
