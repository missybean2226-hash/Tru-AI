-- Give the dedicated worker access to queue rows only.
-- The role is created separately as a least-privilege Neon read_write role.
DROP POLICY IF EXISTS april_execution_worker_queue ON public.april_execution_jobs;
CREATE POLICY april_execution_worker_queue
    ON public.april_execution_jobs
    FOR ALL
    TO april_worker_runtime
    USING (true)
    WITH CHECK (true);
