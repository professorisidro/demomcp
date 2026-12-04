package br.com.isiflix.demomcp.storage;

import org.springframework.data.jpa.repository.JpaRepository;


public interface ErpConnectionRepository
        extends JpaRepository<ErpConnection, String> {}