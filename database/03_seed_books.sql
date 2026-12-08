-- Idempotent seed script for 15 sample books
-- Uses ON CONFLICT (isbn) DO NOTHING to preserve existing records.

INSERT INTO books (isbn, title, author, category, publisher, publish_year, shelf_location, total_copies, available_copies, is_active)
VALUES
    ('9780062315007', 'The Alchemist', 'Paulo Coelho', 'Fiction', 'HarperOne', 2014, 'A-01', 5, 5, TRUE),
    ('9780735211292', 'Atomic Habits', 'James Clear', 'Self-Help', 'Avery', 2018, 'B-02', 6, 6, TRUE),
    ('9781612680194', 'Rich Dad Poor Dad', 'Robert T. Kiyosaki', 'Personal Finance', 'Plata Publishing', 2017, 'C-01', 4, 4, TRUE),
    ('9780857197689', 'The Psychology of Money', 'Morgan Housel', 'Personal Finance', 'Harriman House', 2020, 'C-02', 5, 5, TRUE),
    ('9788173711466', 'Wings of Fire', 'A. P. J. Abdul Kalam', 'Biography', 'Universities Press', 1999, 'D-01', 5, 5, TRUE),
    ('9781982137274', 'The 7 Habits of Highly Effective People', 'Stephen R. Covey', 'Self-Help', 'Simon & Schuster', 2020, 'B-03', 4, 4, TRUE),
    ('9780747532699', 'Harry Potter and the Philosopher''s Stone', 'J. K. Rowling', 'Fiction', 'Bloomsbury', 1997, 'A-02', 6, 6, TRUE),
    ('9780743273565', 'The Great Gatsby', 'F. Scott Fitzgerald', 'Classic Literature', 'Scribner', 2004, 'E-01', 4, 4, TRUE),
    ('9780061120084', 'To Kill a Mockingbird', 'Harper Lee', 'Classic Literature', 'Harper Perennial', 2006, 'E-02', 4, 4, TRUE),
    ('9781585424337', 'Think and Grow Rich', 'Napoleon Hill', 'Self-Help', 'TarcherPerigee', 2005, 'B-04', 5, 5, TRUE),
    ('9780143130727', 'Ikigai', 'Héctor García and Francesc Miralles', 'Self-Help', 'Penguin Life', 2017, 'B-05', 5, 5, TRUE),
    ('9781455586691', 'Deep Work', 'Cal Newport', 'Productivity', 'Grand Central Publishing', 2016, 'F-01', 4, 4, TRUE),
    ('9780735204317', 'The Power of Your Subconscious Mind', 'Joseph Murphy', 'Self-Help', 'TarcherPerigee', 2008, 'B-06', 4, 4, TRUE),
    ('9780132350884', 'Clean Code', 'Robert C. Martin', 'Computer Science', 'Prentice Hall', 2008, 'CS-01', 6, 6, TRUE),
    ('9780262046305', 'Introduction to Algorithms', 'Thomas H. Cormen, Charles E. Leiserson, Ronald L. Rivest, Clifford Stein', 'Computer Science', 'MIT Press', 2022, 'CS-02', 5, 5, TRUE)
ON CONFLICT (isbn) DO NOTHING;
