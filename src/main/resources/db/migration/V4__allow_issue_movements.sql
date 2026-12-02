-- Stock can now also leave the warehouse (an ISSUE movement), so the allowed types grow.
ALTER TABLE stock_movements DROP CONSTRAINT stock_movements_type_check;
ALTER TABLE stock_movements ADD CONSTRAINT stock_movements_type_check
    CHECK (type IN ('RECEIPT', 'ADJUSTMENT', 'ISSUE'));
