--
-- PostgreSQL database dump
--

\restrict Wz5FNun4KsFnAyyJsBQQbnTHYpHbpTGpITjWeTNdafWRHEmvuLRWVUIGl0R1ou6

-- Dumped from database version 13.23
-- Dumped by pg_dump version 18.3

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- Name: public; Type: SCHEMA; Schema: -; Owner: -
--

-- *not* creating schema, since initdb creates it


--
-- Name: item_type_enum; Type: TYPE; Schema: public; Owner: -
--

CREATE TYPE public.item_type_enum AS ENUM (
    'цифровой',
    'физический'
);


--
-- Name: key_status; Type: TYPE; Schema: public; Owner: -
--

CREATE TYPE public.key_status AS ENUM (
    'свободен',
    'продан',
    'зарезервирован'
);


--
-- Name: order_status; Type: TYPE; Schema: public; Owner: -
--

CREATE TYPE public.order_status AS ENUM (
    'новый',
    'оплачен',
    'собирается',
    'выполнен'
);


--
-- Name: physical_edition; Type: TYPE; Schema: public; Owner: -
--

CREATE TYPE public.physical_edition AS ENUM (
    'стандартное',
    'коллекционное'
);


--
-- Name: add_game(character varying, numeric, integer, character varying, character varying, date, character varying, text, text, character varying, character varying); Type: PROCEDURE; Schema: public; Owner: -
--

CREATE PROCEDURE public.add_game(p_title character varying, p_price numeric, p_genre_id integer, p_developer character varying, p_publisher character varying, p_release_date date, p_platform character varying, p_system_requirements text, p_description text, p_image_path character varying, p_age_rating character varying)
    LANGUAGE plpgsql
    AS $$
BEGIN
    INSERT INTO games (
        title, price, genre_id, developer, publisher, 
        release_date, platform, system_requirements, 
        description, image_path, age_rating,
        created_at, updated_at
    ) VALUES (
        p_title, p_price, p_genre_id, p_developer, p_publisher, 
        p_release_date, p_platform, p_system_requirements, 
        p_description, p_image_path, p_age_rating,
        CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
    );
END;
$$;


--
-- Name: add_genre(character varying); Type: PROCEDURE; Schema: public; Owner: -
--

CREATE PROCEDURE public.add_genre(p_title character varying)
    LANGUAGE plpgsql
    AS $$
BEGIN
    INSERT INTO genres (title) VALUES (p_title);
END;
$$;


--
-- Name: confirm_payment(integer); Type: PROCEDURE; Schema: public; Owner: -
--

CREATE PROCEDURE public.confirm_payment(p_order_id integer)
    LANGUAGE plpgsql
    AS $$
DECLARE
    item RECORD;
    available_key_id INT;
BEGIN
    -- 1. Проверяем, существует ли заказ и не оплачен ли он уже
    IF NOT EXISTS (SELECT 1 FROM orders WHERE id = p_order_id AND status = 'новый') THEN
        RAISE EXCEPTION 'Заказ не найден или уже в обработке';
    END IF;

    -- 2. Меняем статус заказа
    UPDATE orders SET status = 'оплачен' WHERE id = p_order_id;

    -- 3. Перебираем все товары в заказе
    FOR item IN SELECT * FROM order_items WHERE order_id = p_order_id LOOP
        
        -- Если это ЦИФРОВАЯ копия:
        IF item.item_type = 'цифровой' THEN
            -- Ищем 1 свободный ключ с блокировкой строки (чтобы два менеджера не продали один ключ)
            SELECT id INTO available_key_id FROM digital_keys 
            WHERE game_id = item.game_id AND status = 'свободен' 
            LIMIT 1 FOR UPDATE; 

            IF available_key_id IS NULL THEN
                RAISE EXCEPTION 'Нет свободных ключей для игры с ID %', item.game_id;
            END IF;

            -- Привязываем ключ к заказу и меняем его статус
            UPDATE digital_keys SET status = 'продан' WHERE id = available_key_id;
            UPDATE order_items SET assigned_key_id = available_key_id WHERE id = item.id;

        -- Если это ФИЗИЧЕСКАЯ копия:
        ELSIF item.item_type = 'физический' THEN
            -- Списываем количество со склада с учетом платформы!
            UPDATE physical_copies 
            SET stock_count = stock_count - item.quantity
            WHERE game_id = item.game_id AND platform = item.platform AND stock_count >= item.quantity;
            
            IF NOT FOUND THEN
                RAISE EXCEPTION 'Недостаточно физических копий на складе для игры с ID % (платформа %)', item.game_id, item.platform;
            END IF;
        END IF;

    END LOOP;
END;
$$;


--
-- Name: delete_game(bigint); Type: PROCEDURE; Schema: public; Owner: -
--

CREATE PROCEDURE public.delete_game(p_id bigint)
    LANGUAGE plpgsql
    AS $$
BEGIN
    DELETE FROM games WHERE id = p_id;
END;
$$;


--
-- Name: delete_genre(integer); Type: PROCEDURE; Schema: public; Owner: -
--

CREATE PROCEDURE public.delete_genre(p_id integer)
    LANGUAGE plpgsql
    AS $$
BEGIN
    DELETE FROM genres WHERE id = p_id;
END;
$$;


--
-- Name: get_all_games(); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.get_all_games() RETURNS TABLE(id bigint, title character varying, price numeric, genre_id integer, genre_name character varying, developer character varying, publisher character varying, release_date date, platform character varying, system_requirements text, description text, image_path character varying, age_rating character varying, created_at timestamp without time zone, updated_at timestamp without time zone)
    LANGUAGE plpgsql
    AS $$
BEGIN
    RETURN QUERY
    SELECT 
        g.id::BIGINT,
        g.title,
        g.price,
        g.genre_id,
        gen.title AS genre_name,
        g.developer,
        g.publisher,
        g.release_date,
        g.platform,
        g.system_requirements,
        g.description,
        g.image_path,
        g.age_rating,
        g.created_at,
        g.updated_at
    FROM games g
    LEFT JOIN genres gen ON g.genre_id = gen.id
    ORDER BY g.title;
END;
$$;


--
-- Name: get_game_by_id(bigint); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.get_game_by_id(p_id bigint) RETURNS TABLE(id bigint, title character varying, price numeric, genre_id integer, genre_name character varying, developer character varying, publisher character varying, release_date date, platform character varying, system_requirements text, description text, image_path character varying, age_rating character varying, created_at timestamp without time zone, updated_at timestamp without time zone)
    LANGUAGE plpgsql
    AS $$
BEGIN
    RETURN QUERY
    SELECT 
        g.id::BIGINT,
        g.title,
        g.price,
        g.genre_id,
        gen.title AS genre_name,
        g.developer,
        g.publisher,
        g.release_date,
        g.platform,
        g.system_requirements,
        g.description,
        g.image_path,
        g.age_rating,
        g.created_at,
        g.updated_at
    FROM games g
    LEFT JOIN genres gen ON g.genre_id = gen.id
    WHERE g.id = p_id;
END;
$$;


--
-- Name: process_audit_log(); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.process_audit_log() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    IF (TG_OP = 'DELETE') THEN
        INSERT INTO audit_log (table_name, operation, changed_by, old_data)
        VALUES (TG_TABLE_NAME, TG_OP, current_user, row_to_json(OLD)::jsonb);
        RETURN OLD;
    ELSIF (TG_OP = 'UPDATE') THEN
        INSERT INTO audit_log (table_name, operation, changed_by, old_data, new_data)
        VALUES (TG_TABLE_NAME, TG_OP, current_user, row_to_json(OLD)::jsonb, row_to_json(NEW)::jsonb);
        RETURN NEW;
    ELSIF (TG_OP = 'INSERT') THEN
        INSERT INTO audit_log (table_name, operation, changed_by, new_data)
        VALUES (TG_TABLE_NAME, TG_OP, current_user, row_to_json(NEW)::jsonb);
        RETURN NEW;
    END IF;
    RETURN NULL;
END;
$$;


--
-- Name: search_games_by_title(character varying); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.search_games_by_title(p_title_pattern character varying) RETURNS TABLE(id bigint, title character varying, price numeric, genre_id integer, genre_name character varying, developer character varying, publisher character varying, release_date date, platform character varying, system_requirements text, description text, image_path character varying, age_rating character varying, created_at timestamp without time zone, updated_at timestamp without time zone)
    LANGUAGE plpgsql
    AS $$
BEGIN
    RETURN QUERY
    SELECT 
        g.id::BIGINT,
        g.title,
        g.price,
        g.genre_id,
        gen.title AS genre_name,
        g.developer,
        g.publisher,
        g.release_date,
        g.platform,
        g.system_requirements,
        g.description,
        g.image_path,
        g.age_rating,
        g.created_at,
        g.updated_at
    FROM games g
    LEFT JOIN genres gen ON g.genre_id = gen.id
    WHERE g.title ILIKE p_title_pattern
    ORDER BY g.title;
END;
$$;


--
-- Name: update_game(bigint, character varying, numeric, integer, character varying, character varying, date, character varying, text, text, character varying, character varying); Type: PROCEDURE; Schema: public; Owner: -
--

CREATE PROCEDURE public.update_game(p_id bigint, p_title character varying, p_price numeric, p_genre_id integer, p_developer character varying, p_publisher character varying, p_release_date date, p_platform character varying, p_system_requirements text, p_description text, p_image_path character varying, p_age_rating character varying)
    LANGUAGE plpgsql
    AS $$
BEGIN
    UPDATE games
    SET 
        title = p_title,
        price = p_price,
        genre_id = p_genre_id,
        developer = p_developer,
        publisher = p_publisher,
        release_date = p_release_date,
        platform = p_platform,
        system_requirements = p_system_requirements,
        description = p_description,
        image_path = p_image_path,
        age_rating = p_age_rating,
        updated_at = CURRENT_TIMESTAMP
    WHERE id = p_id;
END;
$$;


--
-- Name: update_genre(integer, character varying); Type: PROCEDURE; Schema: public; Owner: -
--

CREATE PROCEDURE public.update_genre(p_id integer, p_title character varying)
    LANGUAGE plpgsql
    AS $$
BEGIN
    UPDATE genres SET title = p_title WHERE id = p_id;
END;
$$;


SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: audit_log; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.audit_log (
    id integer NOT NULL,
    table_name character varying(50) NOT NULL,
    operation character varying(10) NOT NULL,
    changed_by character varying(50) NOT NULL,
    changed_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    old_data jsonb,
    new_data jsonb
);


--
-- Name: audit_log_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.audit_log_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: audit_log_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.audit_log_id_seq OWNED BY public.audit_log.id;


--
-- Name: customers; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.customers (
    id integer NOT NULL,
    full_name character varying(255) NOT NULL,
    email character varying(255),
    phone character varying(50)
);


--
-- Name: customers_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.customers_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: customers_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.customers_id_seq OWNED BY public.customers.id;


--
-- Name: digital_keys; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.digital_keys (
    id integer NOT NULL,
    game_id integer,
    key_value character varying(100) NOT NULL,
    status public.key_status DEFAULT 'свободен'::public.key_status
);


--
-- Name: digital_keys_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.digital_keys_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: digital_keys_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.digital_keys_id_seq OWNED BY public.digital_keys.id;


--
-- Name: games; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.games (
    id integer NOT NULL,
    title character varying(255) NOT NULL,
    developer character varying(150),
    publisher character varying(150),
    release_date date,
    platform character varying(100),
    system_requirements text,
    description text,
    cover_image bytea,
    age_rating character varying(10),
    price numeric(10,2) DEFAULT 0.00,
    genre_id integer,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    image_path character varying(255)
);


--
-- Name: games_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.games_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: games_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.games_id_seq OWNED BY public.games.id;


--
-- Name: genres; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.genres (
    id integer NOT NULL,
    title character varying(100) NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP
);


--
-- Name: genres_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.genres_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: genres_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.genres_id_seq OWNED BY public.genres.id;


--
-- Name: order_items; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.order_items (
    id integer NOT NULL,
    order_id integer,
    game_id integer,
    item_type public.item_type_enum NOT NULL,
    quantity integer DEFAULT 1,
    assigned_key_id integer,
    platform character varying(50) DEFAULT 'PC'::character varying,
    CONSTRAINT order_items_quantity_check CHECK ((quantity > 0))
);


--
-- Name: order_items_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.order_items_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: order_items_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.order_items_id_seq OWNED BY public.order_items.id;


--
-- Name: orders; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.orders (
    id integer NOT NULL,
    customer_id integer,
    order_date timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    status public.order_status DEFAULT 'новый'::public.order_status,
    payment_method character varying(100),
    delivery_method character varying(100)
);


--
-- Name: orders_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.orders_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: orders_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.orders_id_seq OWNED BY public.orders.id;


--
-- Name: physical_copies; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.physical_copies (
    id integer NOT NULL,
    game_id integer,
    edition public.physical_edition NOT NULL,
    stock_count integer DEFAULT 0,
    platform character varying(50) DEFAULT 'PC'::character varying,
    CONSTRAINT physical_copies_stock_count_check CHECK ((stock_count >= 0))
);


--
-- Name: physical_copies_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.physical_copies_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: physical_copies_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.physical_copies_id_seq OWNED BY public.physical_copies.id;


--
-- Name: audit_log id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.audit_log ALTER COLUMN id SET DEFAULT nextval('public.audit_log_id_seq'::regclass);


--
-- Name: customers id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customers ALTER COLUMN id SET DEFAULT nextval('public.customers_id_seq'::regclass);


--
-- Name: digital_keys id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.digital_keys ALTER COLUMN id SET DEFAULT nextval('public.digital_keys_id_seq'::regclass);


--
-- Name: games id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.games ALTER COLUMN id SET DEFAULT nextval('public.games_id_seq'::regclass);


--
-- Name: genres id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.genres ALTER COLUMN id SET DEFAULT nextval('public.genres_id_seq'::regclass);


--
-- Name: order_items id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_items ALTER COLUMN id SET DEFAULT nextval('public.order_items_id_seq'::regclass);


--
-- Name: orders id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.orders ALTER COLUMN id SET DEFAULT nextval('public.orders_id_seq'::regclass);


--
-- Name: physical_copies id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.physical_copies ALTER COLUMN id SET DEFAULT nextval('public.physical_copies_id_seq'::regclass);


--
-- Name: audit_log audit_log_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.audit_log
    ADD CONSTRAINT audit_log_pkey PRIMARY KEY (id);


--
-- Name: customers customers_email_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customers
    ADD CONSTRAINT customers_email_key UNIQUE (email);


--
-- Name: customers customers_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customers
    ADD CONSTRAINT customers_pkey PRIMARY KEY (id);


--
-- Name: digital_keys digital_keys_key_value_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.digital_keys
    ADD CONSTRAINT digital_keys_key_value_key UNIQUE (key_value);


--
-- Name: digital_keys digital_keys_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.digital_keys
    ADD CONSTRAINT digital_keys_pkey PRIMARY KEY (id);


--
-- Name: games games_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.games
    ADD CONSTRAINT games_pkey PRIMARY KEY (id);


--
-- Name: genres genres_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.genres
    ADD CONSTRAINT genres_pkey PRIMARY KEY (id);


--
-- Name: order_items order_items_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_items
    ADD CONSTRAINT order_items_pkey PRIMARY KEY (id);


--
-- Name: orders orders_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_pkey PRIMARY KEY (id);


--
-- Name: physical_copies physical_copies_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.physical_copies
    ADD CONSTRAINT physical_copies_pkey PRIMARY KEY (id);


--
-- Name: games audit_games_trigger; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER audit_games_trigger AFTER INSERT OR DELETE OR UPDATE ON public.games FOR EACH ROW EXECUTE FUNCTION public.process_audit_log();


--
-- Name: digital_keys audit_keys_trigger; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER audit_keys_trigger AFTER INSERT OR DELETE OR UPDATE ON public.digital_keys FOR EACH ROW EXECUTE FUNCTION public.process_audit_log();


--
-- Name: orders audit_orders_trigger; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER audit_orders_trigger AFTER INSERT OR DELETE OR UPDATE ON public.orders FOR EACH ROW EXECUTE FUNCTION public.process_audit_log();


--
-- Name: digital_keys digital_keys_game_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.digital_keys
    ADD CONSTRAINT digital_keys_game_id_fkey FOREIGN KEY (game_id) REFERENCES public.games(id) ON DELETE CASCADE;


--
-- Name: games games_genre_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.games
    ADD CONSTRAINT games_genre_id_fkey FOREIGN KEY (genre_id) REFERENCES public.genres(id);


--
-- Name: order_items order_items_assigned_key_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_items
    ADD CONSTRAINT order_items_assigned_key_id_fkey FOREIGN KEY (assigned_key_id) REFERENCES public.digital_keys(id) ON DELETE SET NULL;


--
-- Name: order_items order_items_game_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_items
    ADD CONSTRAINT order_items_game_id_fkey FOREIGN KEY (game_id) REFERENCES public.games(id) ON DELETE RESTRICT;


--
-- Name: order_items order_items_order_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_items
    ADD CONSTRAINT order_items_order_id_fkey FOREIGN KEY (order_id) REFERENCES public.orders(id) ON DELETE CASCADE;


--
-- Name: orders orders_customer_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_customer_id_fkey FOREIGN KEY (customer_id) REFERENCES public.customers(id) ON DELETE SET NULL;


--
-- Name: physical_copies physical_copies_game_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.physical_copies
    ADD CONSTRAINT physical_copies_game_id_fkey FOREIGN KEY (game_id) REFERENCES public.games(id) ON DELETE CASCADE;


--
-- PostgreSQL database dump complete
--

\unrestrict Wz5FNun4KsFnAyyJsBQQbnTHYpHbpTGpITjWeTNdafWRHEmvuLRWVUIGl0R1ou6

