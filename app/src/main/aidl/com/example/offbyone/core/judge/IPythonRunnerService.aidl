package com.example.offbyone.core.judge;

import android.os.ParcelFileDescriptor;
import com.example.offbyone.core.judge.IPythonRunnerCallback;

interface IPythonRunnerService {
    int getPid();
    oneway void warmup(IPythonRunnerCallback callback);
    oneway void execute(in ParcelFileDescriptor requestFd, in ParcelFileDescriptor responseFd, IPythonRunnerCallback callback);
}
