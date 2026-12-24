// Makes every error fail a test. It runs before the tests load.
//
// Mocha stops at an error that comes once its test is over, and Kotlin 2.5.0 loses this error. It
// also loses the errors of tests that do not load. The build then passes without the missing tests.
{
    // Node.js loads this script before Mocha, from another folder
    const { prototype } = globalThis.Mocha
        ?? require(require.resolve('mocha', { paths: [process.cwd()] }));

    const { run } = prototype;
    const loadErrors = [];

    if (globalThis.document) {
        const { error } = console;

        addEventListener('error', event => loadErrors.push(event.error ?? event.message));

        // The page catches the error of a Wasm module, and only logs it
        console.error = (...details) => {
            if (String(details[0]).startsWith('Failed to load')) {
                loadErrors.push(details[1]);
            }

            error(...details);
        };
    }

    prototype.run = function (done) {
        loadErrors.forEach(error => it('the tests load', () => { throw error; }));

        const runner = run.call(this, done);

        let running = false;
        let late = false;

        runner.on('test', () => { running = true; });
        runner.on('test end', () => { running = false; });

        // The reporters only take the error of a running test, so a late one announces it again
        runner.prependListener('fail', test => {
            late = !running;

            if (late) {
                runner.emit('test', test);
            }
        });

        runner.on('fail', test => {
            if (late) {
                runner.emit('test end', test);
            }
        });

        // Mocha only calls it after a late error
        runner.abort = () => runner;

        return runner;
    };
}
