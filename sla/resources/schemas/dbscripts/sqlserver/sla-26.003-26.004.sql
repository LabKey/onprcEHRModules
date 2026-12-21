ALTER TABLE sla.Requestors
    ADD FullName AS
    (firstname + ' ' + lastname);