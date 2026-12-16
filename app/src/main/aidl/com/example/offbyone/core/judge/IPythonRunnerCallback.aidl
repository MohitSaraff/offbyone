package com.example.offbyone.core.judge;

oneway interface IPythonRunnerCallback {
    void onReady(int pid);
    void onCaseStarted(int caseIndex, int totalCases);
    void onFinished(int statusCode);
}
