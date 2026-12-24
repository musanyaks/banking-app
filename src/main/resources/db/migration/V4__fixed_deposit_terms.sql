CREATE TABLE public.fixed_terms (
    account_number varchar(255) NOT NULL PRIMARY KEY,
    maturity date NOT NULL,
    status varchar(255) NOT NULL,
    reason varchar(255)
);
