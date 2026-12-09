package com.volunteerhub.service;

import com.volunteerhub.util.Tx;

/** Điểm mở rộng package-private để unit test chạy nghiệp vụ Service mà không cần CSDL thật. */
@FunctionalInterface
interface TxRunner {
    <T> T run(Tx.Work<T> work);
}
